import asyncio
import random
import time
from collections.abc import AsyncIterator, Awaitable, Callable, Generator
from concurrent.futures import Future
from contextvars import copy_context
from functools import partial
from threading import Thread
from typing import Any, Generic, Self, TypeVar

from ._client import ChangesSince
from ._pages import Item, Page, Pages
from ._share import Stopped, kept_until, stopping, wait_for

Answer = TypeVar("Answer")
Plain = TypeVar("Plain")

BETWEEN_ASKING = 10
"""Seconds before `changes_since` asks again after an empty page, at the least."""


class Background:
    """
    Runs plain calls beside the event loop. Each has a thread of its own, because a shared pool would be full
    as soon as enough calls wait at a limit.
    """

    def __init__(self) -> None:
        self._underway: dict[Future[Any], Future[None]] = {}
        """Each call with the future that stops it."""
        self._closed = False

    async def run(self, call: Callable[[], Answer]) -> Answer:
        if self._closed:
            raise RuntimeError("The client is closed")
        result: Future[Answer] = Future()
        # From here on only the thread ends it. Otherwise asyncio would, when somebody cancels.
        result.set_running_or_notify_cancel()
        stop: Future[None] = Future()
        context = copy_context()
        context.run(stopping.set, stop)
        Thread(target=context.run, args=(_finish, result, call), name="wynnic-call", daemon=True).start()
        self._underway[result] = stop
        result.add_done_callback(self._underway.pop)
        try:
            return await asyncio.wrap_future(result)
        except Stopped:
            raise RuntimeError("The client was closed during this call") from None
        finally:
            _stop(stop)

    async def close(self) -> None:
        self._closed = True
        underway = list(self._underway.items())
        for _, stop in underway:
            _stop(stop)
        await asyncio.gather(*(asyncio.wrap_future(result) for result, _ in underway), return_exceptions=True)


def _finish(result: Future[Answer], call: Callable[[], Answer]) -> None:
    try:
        answer = call()
    except BaseException as error:
        result.set_exception(error)
    else:
        result.set_result(answer)


def _stop(stop: Future[None]) -> None:
    if not stop.done():
        stop.set_result(None)


class Closes:
    def __init__(self) -> None:
        self._background = Background()

    async def close(self) -> None:
        """
        Ends every call that is underway, and waits for that. Such a call, and each later one, raises a `RuntimeError`.
        Only a connection that is still being made can't be ended. It goes on in a thread that doesn't keep your program running, usually until `timeout` at the latest.
        """
        await self._background.close()

    async def __aenter__(self) -> Self:
        return self

    async def __aexit__(self, *_: object) -> None:
        await self.close()


class Subject(Generic[Plain]):
    def __init__(self, background: Background, plain: Plain) -> None:
        self._background = background
        self._plain = plain


class AsyncPages(Generic[Item, Page]):
    """Results that come in pages. An `async for` loop gives them one by one, and loads the next page when it needs it."""

    def __init__(self, background: Background, plain: Pages[Item, Page]) -> None:
        self._background = background
        self._plain = plain

    def pages(self) -> AsyncIterator[Page]:
        """The same results page by page, for what a page says besides its results."""
        return self._load()

    async def __aiter__(self) -> AsyncIterator[Item]:
        async for page in self._load():
            for item in page["data"]:
                yield item

    async def _load(self) -> AsyncIterator[Any]:
        pages = self._plain.pages()
        while (page := await self._background.run(lambda: next(pages, None))) is not None:
            yield page


class AsyncChangesSince(Awaitable[ChangesSince]):
    """`await` gives one page. `async for` gives this page and all later ones, without an end."""

    def __init__(self, background: Background, ask: Callable[[str], ChangesSince], place: str) -> None:
        self._background = background
        self._ask = ask
        self._place = place

    def __await__(self) -> Generator[Any, None, ChangesSince]:
        return self._background.run(partial(self._ask, self._place)).__await__()

    async def __aiter__(self) -> AsyncIterator[ChangesSince]:
        place = self._place
        if not place:
            # Without one, the API would begin with the newest captures.
            raise ValueError("This needs a place: the `next` that you saved, the `since` of the map now, or `latest`")
        while True:
            page, until = await self._background.run(partial(self._ask_for_loop, place))
            yield page
            place = page["next"]
            if not page["data"]:
                # Any earlier, and it could get the same empty page from memory.
                seconds = max(BETWEEN_ASKING, until - time.time()) + random.uniform(1, 2)
                await self._background.run(partial(wait_for, Future(), seconds))

    def _ask_for_loop(self, place: str) -> tuple[ChangesSince, float]:
        return self._ask(place), kept_until.get()
