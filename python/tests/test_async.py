"""What only the async client has. The shared cases run through it in test_cases.py."""

import asyncio
import inspect
import os
import threading
import time
import unittest
from collections.abc import Callable
from typing import Any
from unittest import mock

from wynnic import AsyncClient, Client
from stand_in import StandIn

A_GUILD: dict[str, Any] = {"body": {"data": {"name": "Aequitas"}}}
AT_A_LIMIT: dict[str, Any] = {"status": 429, "headers": {"Retry-After": "30"}}
MORE_THAN_THE_DEFAULT_POOL = min(32, (os.cpu_count() or 1) + 4) + 10


def change_page(next: str, *changes: str) -> dict[str, Any]:
    return {"body": {"data": [{"id": change} for change in changes], "next": next}}


def threads_of_the_library() -> list[threading.Thread]:
    return [thread for thread in threading.enumerate() if thread.name.startswith("wynnic")]


class AsyncClientTest(unittest.IsolatedAsyncioTestCase):
    def setUp(self) -> None:
        self.server = StandIn()
        self.addCleanup(self.server.close)

    def client(self, *answers: dict[str, Any], **settings: Any) -> AsyncClient:
        self.server.expected = [{"answer": answer} for answer in answers]
        return AsyncClient(api_address=self.server.addresses["api"], data_address=self.server.addresses["data"], **settings)

    async def wait_until(self, is_true: Callable[[], bool]) -> None:
        async with asyncio.timeout(5):
            while not is_true():
                await asyncio.sleep(0.01)

    async def test_many_calls_that_wait_hold_up_neither_the_program_nor_another_call(self) -> None:
        for what, answer in {"at a limit": AT_A_LIMIT, "for a slow answer": A_GUILD | {"delay": 3}}.items():
            with self.subTest(what):
                self.server.came.clear()
                async with self.client(*[answer] * MORE_THAN_THE_DEFAULT_POOL, A_GUILD) as api:
                    waiting = [asyncio.create_task(api.guilds.get(str(guild))) for guild in range(MORE_THAN_THE_DEFAULT_POOL)]
                    await self.wait_until(lambda: len(self.server.came) == MORE_THAN_THE_DEFAULT_POOL)

                    longest = 0.0

                    async def go_on() -> None:
                        nonlocal longest
                        while True:
                            begun = time.monotonic()
                            await asyncio.sleep(0.01)
                            longest = max(longest, time.monotonic() - begun)

                    bot = asyncio.create_task(go_on())
                    begun = time.monotonic()
                    self.assertEqual(await api.guilds.get("another"), {"name": "Aequitas"})
                    self.assertLess(time.monotonic() - begun, 1)
                    bot.cancel()
                    self.assertLess(longest, 0.5)
                    self.assertFalse(any(task.done() for task in waiting))
                    for task in waiting:
                        task.cancel()
                    await asyncio.wait(waiting)

    async def test_a_cancelled_call_returns_at_once_and_leaves_nothing_running(self) -> None:
        for what, answer in {"at a limit": AT_A_LIMIT, "for an answer": A_GUILD | {"delay": 2}}.items():
            with self.subTest(what):
                self.server.came.clear()
                call = asyncio.create_task(self.client(answer).guilds.get("one"))
                await self.wait_until(lambda: len(self.server.came) == 1)
                begun = time.monotonic()
                call.cancel()
                with self.assertRaises(asyncio.CancelledError):
                    await call
                self.assertLess(time.monotonic() - begun, 0.2)
                await self.wait_until(lambda: not threads_of_the_library())
                self.assertLess(time.monotonic() - begun, 1)

    async def test_cancelling_one_call_does_not_cancel_an_equal_one(self) -> None:
        api = self.client(A_GUILD | {"delay": 0.3}, A_GUILD)
        first = asyncio.create_task(api.guilds.get("one"))
        await self.wait_until(lambda: len(self.server.came) == 1)
        second = asyncio.create_task(api.guilds.get("one"))
        await asyncio.sleep(0.05)
        first.cancel()
        self.assertEqual(await second, {"name": "Aequitas"})

    async def test_closing_ends_the_calls_that_wait_and_leaves_nothing_running(self) -> None:
        api = self.client(AT_A_LIMIT)
        call = asyncio.create_task(api.guilds.get("one"))
        await self.wait_until(lambda: len(self.server.came) == 1)
        begun = time.monotonic()
        await api.close()
        await self.wait_until(lambda: not threads_of_the_library())
        self.assertLess(time.monotonic() - begun, 1)
        with self.assertRaisesRegex(RuntimeError, "closed"):
            await call
        with self.assertRaisesRegex(RuntimeError, "closed"):
            await api.guilds.get("one")
        await api.close()

    async def test_closing_ends_a_loop_that_waits_for_news(self) -> None:
        api = self.client(change_page("1"))
        came: list[Any] = []

        async def follow() -> None:
            async for page in api.territories.changes_since("latest"):
                came.append(page)

        following = asyncio.create_task(follow())
        await self.wait_until(lambda: len(came) == 1)
        await asyncio.sleep(0.05)
        await api.close()
        async with asyncio.timeout(1):
            with self.assertRaisesRegex(RuntimeError, "closed"):
                await following

    async def test_changes_since_goes_on_from_page_to_page_and_waits_after_an_empty_one(self) -> None:
        api = self.client(change_page("4", "3", "4"), change_page("4"), change_page("5", "5"))
        found, waited = [], []
        with mock.patch("wynnic._background.wait_for", lambda _, seconds: waited.append((len(self.server.came), seconds))):
            async for page in api.territories.changes_since("2", territory="Ragni"):
                found.append([change["id"] for change in page["data"]])
                if page["next"] == "5":
                    break
        self.assertEqual(found, [["3", "4"], [], ["5"]])
        self.assertEqual([request["query"] for request in self.server.came], [{"since": since, "territory": "Ragni"} for since in "244"])
        [(after, seconds)] = waited
        self.assertEqual(after, 2)
        self.assertTrue(11 <= seconds <= 12, seconds)

    async def test_a_loop_over_changes_since_needs_a_place(self) -> None:
        with self.assertRaisesRegex(ValueError, "needs a place"):
            await anext(aiter(self.client().territories.changes_since("")))
        self.assertEqual(self.server.came, [])

    def test_a_client_can_be_made_before_there_is_an_event_loop(self) -> None:
        api = self.client(A_GUILD, A_GUILD)

        async def ask(guild: str) -> Any:
            return await api.guilds.get(guild)

        for guild in ("one", "two"):
            self.assertEqual(asyncio.run(ask(guild)), {"name": "Aequitas"})


class SameMethodsTest(unittest.TestCase):
    def test_both_clients_have_the_same_settings_and_methods(self) -> None:
        plain, other = Client(), AsyncClient()
        self.assertEqual(inspect.signature(Client), inspect.signature(AsyncClient))
        self.assertEqual(methods_of(plain), methods_of(other))
        self.assertIn("territories.changes_since", methods_of(plain))


def methods_of(client: Client | AsyncClient) -> dict[str, Any]:
    return {
        f"{subject}.{name}": (list(inspect.signature(method).parameters.values()), (inspect.getdoc(method) or "").partition("\n`await`")[0])
        for subject, methods in vars(client).items()
        if not subject.startswith("_")
        for name, method in inspect.getmembers(methods, inspect.ismethod)
        if not name.startswith("_")
    }


if __name__ == "__main__":
    unittest.main()
