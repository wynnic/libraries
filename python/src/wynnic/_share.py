import math
import time
from collections.abc import Callable
from concurrent.futures import FIRST_COMPLETED, Future, wait
from contextvars import ContextVar
from dataclasses import dataclass
from threading import Lock
from typing import Any, NamedTuple

stopping: ContextVar[Future[None]] = ContextVar("stopping", default=Future())
"""Set this to a future of your own around a call. Once that is done, the call ends with `Stopped`, wherever it waits."""

kept_until: ContextVar[float] = ContextVar("kept_until", default=0)
"""Until when the last answer here is given from memory, in seconds since 1970."""


class Stopped(BaseException):
    """Whoever asked doesn't want the answer any more. Like `KeyboardInterrupt`, it is no `Exception`, so nothing tries again after it."""


def wait_for(future: Future[Any], seconds: float = math.inf) -> bool:
    """False when the time is up."""
    stopped = stopping.get()
    until = time.monotonic() + seconds
    while True:
        if stopped.done():
            raise Stopped
        if future.done():
            return True
        left = until - time.monotonic()
        if left <= 0:
            return False
        # In short steps, because Ctrl+C doesn't end a long one on Windows.
        wait((future, stopped), min(left, 0.5), FIRST_COMPLETED)


@dataclass
class Waited:
    """How long one call has waited so far, for a call that needs several requests."""

    seconds: float = 0


class _Underway(NamedTuple):
    result: Future[Any]
    waited: Waited


class Shared:
    """
    Work that several threads want at the same time is done once, by the first of them. It waits as long as that one may.
    Who joins it gets the same answer or error at the same time, and what it waited meanwhile counts for them too.
    """

    def __init__(self) -> None:
        self._lock = Lock()
        self._underway: dict[str, _Underway] = {}

    def once(self, name: str, work: Callable[[], Any], waited: Waited) -> Any:
        while True:
            with self._lock:
                first = self._underway.get(name)
                if first is None:
                    mine: Future[Any] = Future()
                    self._underway[name] = _Underway(mine, waited)
                    break
                before = first.waited.seconds
            wait_for(first.result)
            waited.seconds += first.waited.seconds - before
            # When the first one was stopped, the next one begins again.
            if not first.result.cancelled():
                return first.result.result()
        try:
            answer = work()
        except Exception as error:
            self._done(name)
            mine.set_exception(error)
            raise
        except BaseException:
            self._done(name)
            mine.cancel()
            raise
        self._done(name)
        mine.set_result(answer)
        return answer

    def _done(self, name: str) -> None:
        with self._lock:
            del self._underway[name]
