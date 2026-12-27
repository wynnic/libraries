import math
import time
from collections.abc import Callable
from concurrent.futures import FIRST_COMPLETED, Future, wait
from contextvars import ContextVar
from threading import Lock
from typing import Any

stopping: ContextVar[Future[None]] = ContextVar("stopping", default=Future())
"""Set this to a future of your own around a call. Once that is done, the call ends with `Stopped`, wherever it waits."""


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


class Shared:
    """Work that several threads want at the same time is done once, by the first of them."""

    def __init__(self) -> None:
        self._lock = Lock()
        self._underway: dict[str, Future[Any]] = {}

    def once(self, name: str, work: Callable[[], Any]) -> Any:
        while True:
            with self._lock:
                result = self._underway.get(name)
                if result is None:
                    mine = self._underway[name] = Future()
                    break
            wait_for(result)
            # When the first one was stopped, the next one begins again.
            if not result.cancelled():
                return result.result()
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
