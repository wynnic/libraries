import json
import re
import time
from collections.abc import Callable
from concurrent.futures import Future
from datetime import datetime, timezone
from email.message import Message
from threading import Lock
from typing import Any, NamedTuple, TypeVar
from urllib.parse import urlencode, urlsplit
from urllib.request import Request

from ._about import LIBRARY
from ._errors import ApiError, LimitError, NoAnswerError
from ._send import Response, send
from ._share import Shared, Waited, kept_until, wait_for

Answer = TypeVar("Answer")
Query = dict[str, str | int | datetime | None]

MOST_KEPT = 100
TRY_AGAIN_AT = (429, 502, 503, 504)
PAUSES = (0.5, 1)
"""Seconds before the second and the third try, when the answer doesn't say how long."""


class _Kept(NamedTuple):
    answer: Any
    tag: str | None
    until: float


class _Failure(NamedTuple):
    error: Exception
    final: bool
    seconds: int | None = None


class Asker:
    """
    Asks any address, keeps answers, waits and tries again.
    What one asker keeps can depend on its key, so it is never shared with another one.
    """

    def __init__(self, *, key: str | None = None, program: str | None, longest_wait: float, timeout: float, more_tries: int) -> None:
        # Python would refuse some of these too, but its error shows the whole header with the key.
        if key and not re.fullmatch(r"[\x21-\x7e]+", key):
            raise ValueError("The key has a space, a line break or another character that no key has")
        if program and not re.fullmatch(r"[\x20-\x7e]+", program):
            raise ValueError("The name of the program can only have plain ASCII characters")
        if not 0 <= longest_wait <= 3600:
            raise ValueError("longest_wait is in seconds, from 0 to 3600")
        if not 0 < timeout <= 3600:
            raise ValueError("timeout is in seconds, more than 0 and at most 3600")
        if more_tries not in (0, 1, 2):
            raise ValueError("more_tries is 0, 1 or 2")
        self._key = key
        self._user_agent = f"{LIBRARY} {program}" if program else LIBRARY
        self._longest_wait = longest_wait
        self._timeout = timeout
        self._more_tries = more_tries
        self._shared = Shared()
        self._kept: dict[str, _Kept] = {}
        self._lock = Lock()

    def ask(self, url: str, read: Callable[[bytes], Answer], waited: Waited | None = None, keeps: bool = True) -> Answer:
        """If `read` throws, the answer is not kept. `keeps=False` leaves it out of memory here, for a caller that keeps it itself or an answer that nobody may keep."""
        waited = waited or Waited()

        def work() -> Any:
            before = self._kept.get(url)
            if before and time.time() < before.until:
                return before.answer
            answer = self._ask_until_answered(url, read, before, waited)
            with self._lock:
                if not keeps:
                    self._kept.pop(url, None)
                elif len(self._kept) > MOST_KEPT:
                    del self._kept[next(iter(self._kept))]
            return answer

        answer = self._shared.once(url, work, waited)
        kept = self._kept.get(url)
        kept_until.set(kept.until if kept else 0)
        return answer

    def _ask_until_answered(self, url: str, read: Callable[[bytes], Any], before: _Kept | None, waited: Waited) -> Any:
        for pause in (*PAUSES[: self._more_tries], None):
            result = self._ask_once(url, read, before)
            if not isinstance(result, _Failure):
                return result
            if result.final or pause is None:
                break
            left = max(self._longest_wait - waited.seconds, 0)
            wait = min(pause, left) if result.seconds is None else result.seconds
            if wait > left:
                break
            wait_for(Future(), wait)
            waited.seconds += wait
        raise result.error

    def _ask_once(self, url: str, read: Callable[[bytes], Any], before: _Kept | None) -> Any:
        begun = time.time()
        host = urlsplit(url).netloc
        request = self._request(url, before)
        try:
            response = send(request, self._timeout)
        except TimeoutError as cause:
            return _Failure(_no_answer(f"No answer from {host} within {self._timeout:g} seconds", cause), final=True)
        except Exception as cause:
            return _Failure(_no_answer(f"No answer from {host}", cause), final=False)
        if response.status == 304 and before:
            return self._keep(url, before.answer, response.headers, begun, before.tag)
        if 200 <= response.status < 300:
            return self._keep(url, read(response.body), response.headers, begun)
        seconds = _seconds_in(response.headers, "Retry-After")
        return _Failure(_problem_in(response, seconds), response.status not in TRY_AGAIN_AT, seconds)

    def _request(self, url: str, before: _Kept | None) -> Request:
        request = Request(url, headers={"User-Agent": self._user_agent, "Accept-Encoding": "gzip"})
        if before and before.tag:
            request.add_header("If-None-Match", before.tag)
        if self._key:
            # Such a header stays behind when the address redirects.
            request.add_unredirected_header("Authorization", f"Bearer {self._key}")
        return request

    def _keep(self, url: str, answer: Any, headers: Message, begun: float, old_tag: str | None = None) -> Any:
        rules = ", ".join(headers.get_all("Cache-Control", []))
        max_age = re.search(r"(?:^|[\s,])max-age=(\d{1,12})", rules, re.IGNORECASE)
        fresh = (int(max_age[1]) if max_age else 0) - (_seconds_in(headers, "Age") or 0)
        tag = headers.get("ETag") or old_tag
        self._forget(url)
        if "no-store" not in rules.lower() and (tag or fresh > 0):
            with self._lock:
                self._kept[url] = _Kept(answer, tag, begun + fresh)
        return answer

    def _forget(self, url: str) -> None:
        with self._lock:
            self._kept.pop(url, None)


class Api:
    """The addresses under one base, asked with one asker."""

    def __init__(self, asker: Asker, address: str) -> None:
        self._asker = asker
        self._base = address.removesuffix("/")

    def get(self, path: str, query: Query | None = None, read: Callable[[bytes], Any] = json.loads, waited: Waited | None = None, keeps: bool = True) -> Any:
        """Reads JSON unless `read` says otherwise. `keeps` is as for `ask`."""
        # Half a character becomes a question mark, as in Java. Python's own error would show the text.
        asked = urlencode({name: _text(value) for name, value in (query or {}).items() if value is not None}, errors="replace")
        url = f"{self._base}{path}?{asked}" if asked else self._base + path

        def read_or_fail(body: bytes) -> Any:
            try:
                return read(body)
            except Exception as cause:
                raise NoAnswerError(f"We can't read the answer from {urlsplit(url).netloc}") from cause

        return self._asker.ask(url, read_or_fail, waited, keeps)


class WithoutKey(Api):
    """For what needs a key, when there is none. It fails here, so that nothing is sent."""

    def get(self, path: str, query: Query | None = None, read: Callable[[bytes], Any] = json.loads, waited: Waited | None = None, keeps: bool = True) -> Any:
        raise ValueError("This needs a key of your project: Client(key=...). Create one in the developer panel, in your project's Data tab.")


def _text(value: str | int | datetime) -> str:
    if isinstance(value, datetime):
        return value.astimezone(timezone.utc).isoformat().replace("+00:00", "Z")
    return str(value).lower() if isinstance(value, bool) else str(value)


def _no_answer(message: str, cause: Exception) -> NoAnswerError:
    error = NoAnswerError(message)
    error.__cause__ = cause
    return error


def _seconds_in(headers: Message, name: str) -> int | None:
    value = headers.get(name, "")
    return int(value) if re.fullmatch("[0-9]{1,12}", value) else None


def _problem_in(response: Response, seconds: int | None) -> ApiError:
    try:
        problem = json.loads(response.body)
    except ValueError:
        problem = None
    if not isinstance(problem, dict):
        # Something in front of the API answered, with a page of its own.
        problem = {}
    is_limit = response.status == 429 or problem.get("type") == "/errors#lookups-used-up"
    kind = LimitError if is_limit else ApiError
    return kind(
        type=problem.get("type") or "about:blank",
        status=response.status,
        detail=problem.get("detail") or f"The API answered with status {response.status}.",
        request_id=problem.get("requestId") or response.headers.get("X-Request-Id"),
        seconds=seconds,
    )
