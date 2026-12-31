"""Runs the shared cases. The rules are in cases/README.md."""

import asyncio
import base64
import json
import re
import tempfile
import time
import tomllib
import traceback
import unittest
from concurrent.futures import ThreadPoolExecutor
from itertools import islice
from pathlib import Path
from threading import Thread
from typing import Any
from unittest import mock
from urllib.parse import quote

from wynnic import ApiError, AsyncClient, AsyncPages, Client, LimitError, NoAnswerError, Pages
from stand_in import StandIn

TESTS = Path(__file__).parent
CASES = TESTS.parents[1] / "cases"
# A lookup without a key is a mistake in the program, so it is no error of the library's own.
ERRORS = {"api": ApiError, "limit": LimitError, "no-answer": NoAnswerError, "no-key": ValueError}
PROJECT = tomllib.loads((TESTS.parent / "pyproject.toml").read_text("utf-8"))["project"]
LIBRARY = f"{PROJECT['name']}-python/{PROJECT['version']}"


def python_name(name: str) -> str:
    return "from_" if name == "from" else re.sub("[A-Z]", lambda capital: f"_{capital[0].lower()}", name)


def in_python(settings: dict[str, Any]) -> dict[str, Any]:
    return {python_name(name): value for name, value in settings.items()}


class SharedCases(unittest.TestCase):
    maxDiff = None
    client: type[Client] | type[AsyncClient] = Client

    def run_case(self, text: str) -> None:
        not_in = json.loads(text).get("notIn", {})
        if "python" in not_in:
            self.skipTest(not_in["python"])
        check_known(json.loads(text))
        if self.client is Client and "territories.follow" in text:
            self.skipTest("Only the async client has a loop that follows captures")
        server = StandIn()
        self.addCleanup(server.close)
        for place, address in server.addresses.items():
            text = text.replace(f"{{{place}}}", address)
        case = json.loads(text.replace("{library}", LIBRARY))
        requests = server.expected = case.get("requests", [])

        settings = in_python(case.get("client", {}))
        self.key = settings.get("key")
        if settings.pop("folder", False):
            folder = tempfile.TemporaryDirectory()
            self.addCleanup(folder.cleanup)
            settings["folder"] = folder.name

        def start() -> Client | AsyncClient:
            return self.client(**settings, api_address=server.addresses["api"], data_address=server.addresses["data"])

        if case.get("refused"):
            with self.assertRaises(ValueError) as refused:
                start()
            return self.check_safe("".join(traceback.format_exception(refused.exception)))

        clock, passed = time.time, 0.0
        self.enterContext(mock.patch("time.time", lambda: clock() + passed))
        pauses: dict[int, float] = {}

        def pause(_: Any, seconds: float) -> None:
            nonlocal passed
            pauses[len(server.came)] = seconds
            passed += seconds

        self.enterContext(mock.patch("wynnic._background.wait_for", pause))
        self.api = start()
        self.check_safe(f"{self.api!r} {vars(self.api)}")
        for step in case.get("calls", []):
            if "pass" in step:
                passed += step["pass"]
            elif "restart" in step:
                self.api = start()
            else:
                together = step if isinstance(step, list) else [step]
                with ThreadPoolExecutor(len(together)) as threads:
                    list(threads.map(self.check, together))

        sent = [{"to": "api", "query": {}, "headers": {}} | request for request in requests]
        self.assertEqual(server.came, [{part: request[part] for part in ("to", "path", "query", "headers")} for request in sent])
        for index, request in enumerate(requests):
            self.assertGreaterEqual(server.waits[index], request.get("after", 0), f"Request {index + 1} came too early")
            shortest, longest = request.get("pause", (0, 0))
            wanted = pauses.get(index, 0)
            self.assertTrue(shortest <= wanted <= longest, f"The library wanted to wait {wanted} seconds before request {index + 1}")

    def check(self, call: dict[str, Any]) -> None:
        begun = time.monotonic()
        if "gives" in call:
            got = self.answer(call)
            if isinstance(got, bytes):
                got = base64.b64encode(got).decode()
            self.assertEqual(only_named_in(call["gives"], got), call["gives"])
        else:
            fields = in_python(call["fails"])
            kind: type[Exception] = ERRORS[fields.pop("error")]
            with self.assertRaises(kind) as failed:
                self.answer(call)
            self.assertEqual({name: getattr(failed.exception, name) for name in fields}, fields)
            self.check_safe(everything_in(failed.exception))
            if shared := shared_item_in(call):
                printed = f"{failed.exception!r}" + "".join(traceback.format_exception(failed.exception))
                for item in (shared, quote(shared)):
                    self.assertNotIn(item, printed, "The error shows the item")
            if kind is ValueError:
                self.assertIn("needs a key", str(failed.exception))
        self.assertLess(time.monotonic() - begun, call.get("within", float("inf")), f"{call['call']} took too long")

    def answer(self, call: dict[str, Any]) -> Any:
        subject, method = call["call"].replace("follow", "changesSince").split(".")
        # An advert to draw is one dictionary, as in an answer.
        is_named = [isinstance(one, dict) and method != "advert" for one in call["with"]]
        values = [one for one, named in zip(call["with"], is_named) if not named]
        named = {name: value for one, named in zip(call["with"], is_named) if named for name, value in in_python(one).items()}
        result = getattr(getattr(self.api, python_name(subject)), python_name(method))(*values, **named)
        if not isinstance(result, Pages):
            return self.awaited(result, call)
        return list(islice(result.pages() if call.get("byPage") else result, call.get("take")))

    def awaited(self, result: Any, _: dict[str, Any]) -> Any:
        return result

    def check_safe(self, printed: str) -> None:
        for secret in (self.key and self.key.strip(), "authorization", LIBRARY):
            if secret:
                self.assertNotIn(secret.lower(), printed.lower(), "The error or the client shows the key or the headers")


class SharedCasesAsync(SharedCases):
    """The same cases, with every call in one event loop."""

    client = AsyncClient

    def setUp(self) -> None:
        self.loop = asyncio.new_event_loop()
        thread = Thread(target=self.loop.run_forever)
        thread.start()
        self.addCleanup(self.loop.close)
        self.addCleanup(thread.join)
        self.addCleanup(self.loop.call_soon_threadsafe, self.loop.stop)

    def awaited(self, result: Any, call: dict[str, Any]) -> Any:
        async def read() -> Any:
            if not isinstance(result, AsyncPages) and call["call"] != "territories.follow":
                return await result
            read: list[Any] = []
            async for one in result.pages() if call.get("byPage") else result:
                read.append(one)
                if len(read) == call.get("take"):
                    break
            return read

        return asyncio.run_coroutine_threadsafe(read(), self.loop).result()


def shared_item_in(call: dict[str, Any]) -> str | None:
    """The characters of a shared item that a call was given. They may not be in an error."""
    if call["call"] in ("sharedItems.read", "itemPictures.shared"):
        return call["with"][0]
    return call["with"][0].get("sharedItem") if call["call"] == "itemPictures.advert" else None


def everything_in(error: BaseException | None) -> str:
    """Also the variables of each function on the way, because some tools report them."""
    if error is None:
        return ""
    frames = [frame.f_locals for frame, _ in traceback.walk_tb(error.__traceback__) if not frame.f_code.co_filename.startswith(str(TESTS))]
    return f"{error!r} {error} {vars(error)} {frames}" + everything_in(error.__cause__) + everything_in(error.__context__)


def only_named_in(expected: Any, actual: Any) -> Any:
    """Leaves out the fields that the case doesn't name. Lists keep their length."""
    if isinstance(expected, dict) and isinstance(actual, dict):
        return {name: only_named_in(value, actual[name]) for name, value in expected.items() if name in actual}
    if isinstance(expected, list) and isinstance(actual, list) and len(expected) == len(actual):
        return [only_named_in(*pair) for pair in zip(expected, actual)]
    return actual


def check_known(case: dict[str, Any]) -> None:
    """A case with a part that this runner doesn't know must not pass by accident."""

    def only(part: dict[str, Any], names: str) -> None:
        if unknown := part.keys() - set(names.split()):
            raise AssertionError(f"This runner doesn't know {unknown} in a case")

    only(case, "about in notIn client refused requests calls")
    only({case.get("in", "browser"): True}, "browser")
    only(case.get("client", {}), "key program longestWait timeout moreTries folder")
    for request in case.get("requests", []):
        only(request, "to path query headers after pause answer")
        only({request.get("to", "api"): True}, "api data elsewhere")
        only(request["answer"], "status headers body text base64 delay drop")
    for step in case.get("calls", []):
        for call in step if isinstance(step, list) else [step]:
            if "pass" in call or "restart" in call:
                only(call, "pass" if "pass" in call else "restart")
                continue
            only(call, "call with gives fails within take byPage")
            if ("gives" in call) == ("fails" in call):
                raise AssertionError("A call either gives something or fails")
            only(call.get("fails", {}), "error type status detail requestId seconds")
            only({call.get("fails", {}).get("error", "api"): True}, " ".join(ERRORS))


def add_case(file: Path) -> None:
    text = file.read_text("utf-8")

    def test(self: SharedCases) -> None:
        self.run_case(text)

    test.__doc__ = json.loads(text)["about"]
    setattr(SharedCases, f"test_{file.stem.replace('-', '_')}", test)


for file in sorted(CASES.glob("*.json")):
    add_case(file)

if __name__ == "__main__":
    unittest.main()
