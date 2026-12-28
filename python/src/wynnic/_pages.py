import math
from collections.abc import Iterator
from typing import Any, Generic, TypeVar

from ._ask import Api, Query

Item = TypeVar("Item")
Page = TypeVar("Page")


class Pages(Generic[Item, Page]):
    """Results that come in pages. A `for` loop gives them one by one, and loads the next page when it needs it."""

    def __init__(self, api: Api, path: str, query: Query, limit: int | None, after: str | None, largest: int = 1000) -> None:
        """`largest` is how many results the API gives in one page at most."""
        self._api = api
        self._path = path
        self._query = query
        self._limit = limit
        self._after = after
        self._largest = largest

    def pages(self) -> Iterator[Page]:
        """The same results page by page, for what a page says besides its results."""
        return self._load()

    def __iter__(self) -> Iterator[Item]:
        for page in self._load():
            yield from page["data"]

    def _load(self) -> Iterator[Any]:
        left = math.inf if self._limit is None else self._limit
        after = self._after
        while True:
            page = self._api.get(self._path, {**self._query, "limit": int(min(left, self._largest)), "after": after})
            yield page
            left -= len(page["data"])
            after = page["next"]
            if not after or left <= 0:
                return
