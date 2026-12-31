"""What only Python has, or what can't be seen in a shared case."""

import gzip
import json
import pickle
import threading
import time
import unittest
from collections.abc import Callable
from concurrent.futures import Future, ThreadPoolExecutor
from contextvars import copy_context
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler
from typing import Any
from unittest import mock

import stand_in
from wynnic import AdvertToDraw, ApiError, Client, LimitError, NoAnswerError
from wynnic._share import Stopped, stopping
from stand_in import StandIn

KEPT = {"Cache-Control": "max-age=300"}
A_GUILD: dict[str, Any] = {"body": {"data": {"name": "Aequitas"}}}


class ClientTest(unittest.TestCase):
    def setUp(self) -> None:
        self.server = StandIn()
        self.addCleanup(self.server.close)

    def client(self, *answers: dict[str, Any], **settings: Any) -> Client:
        self.server.expected = [{"answer": answer} for answer in answers]
        return Client(api_address=self.server.addresses["api"], data_address=self.server.addresses["data"], **settings)

    def wait_until(self, is_true: Callable[[], bool]) -> None:
        until = time.monotonic() + 2
        while not is_true():
            self.assertLess(time.monotonic(), until, "It took too long")
            time.sleep(0.01)

    def test_a_call_that_waits_does_not_hold_up_another_one(self) -> None:
        api = self.client({"status": 429, "headers": {"Retry-After": "1"}}, A_GUILD, A_GUILD)
        with ThreadPoolExecutor() as threads:
            waiting = threads.submit(api.guilds.get, "one")
            self.wait_until(lambda: len(self.server.came) == 1)
            self.assertEqual(api.guilds.get("two"), {"name": "Aequitas"})
            self.assertFalse(waiting.done())
            self.assertEqual(waiting.result(), {"name": "Aequitas"})

    def test_a_call_can_be_stopped_while_it_waits(self) -> None:
        answers: dict[str, dict[str, Any]] = {"at a limit": {"status": 429, "headers": {"Retry-After": "30"}}, "for an answer": A_GUILD | {"delay": 1}}
        for what, answer in answers.items():
            with self.subTest(what), ThreadPoolExecutor() as threads:
                api = self.client(*[answer] * 9)
                before = len(self.server.came)
                stop: Future[None] = Future()
                context = copy_context()
                context.run(stopping.set, stop)
                call = threads.submit(context.run, api.guilds.get, "one")
                self.wait_until(lambda: len(self.server.came) > before)
                time.sleep(0.05)
                stop.set_result(None)
                begun = time.monotonic()
                self.assertIsInstance(call.exception(), Stopped)
                self.wait_until(lambda: not any(thread.name.startswith("wynnic") for thread in threading.enumerate()))
                self.assertLess(time.monotonic() - begun, 0.5)

    def test_stopping_one_call_does_not_stop_an_equal_one(self) -> None:
        api = self.client(A_GUILD | {"delay": 0.3}, A_GUILD)
        stop: Future[None] = Future()
        context = copy_context()
        context.run(stopping.set, stop)
        with ThreadPoolExecutor() as threads:
            first = threads.submit(context.run, api.guilds.get, "one")
            self.wait_until(lambda: len(self.server.came) == 1)
            second = threads.submit(api.guilds.get, "one")
            time.sleep(0.05)
            stop.set_result(None)
            self.assertIsInstance(first.exception(), Stopped)
            self.assertEqual(second.result(), {"name": "Aequitas"})

    def test_an_answer_that_drips_in_does_not_escape_the_timeout(self) -> None:
        def drip(request: BaseHTTPRequestHandler, _: Any) -> None:
            request.send_response(200)
            request.end_headers()
            for _ in range(30):
                request.wfile.write(b" ")
                time.sleep(0.05)

        api = self.client({}, timeout=0.3)
        begun = time.monotonic()
        with mock.patch.object(stand_in, "give", drip), self.assertRaisesRegex(NoAnswerError, "within 0.3 seconds"):
            api.guilds.get("one")
        self.assertLess(time.monotonic() - begun, 0.8)

    def test_it_asks_for_compressed_answers_and_unpacks_them(self) -> None:
        def packed(request: BaseHTTPRequestHandler, _: Any) -> None:
            self.assertEqual(request.headers["Accept-Encoding"], "gzip")
            request.send_response(200)
            request.send_header("Content-Encoding", "gzip")
            request.end_headers()
            request.wfile.write(gzip.compress(json.dumps(A_GUILD["body"]).encode()))

        api = self.client({})
        with mock.patch.object(stand_in, "give", packed):
            self.assertEqual(api.guilds.get("one"), {"name": "Aequitas"})

    def test_100_answers_are_kept_and_one_more_pushes_out_the_oldest(self) -> None:
        api = self.client(*[A_GUILD | {"headers": KEPT}] * 102)
        for guild in range(1, 102):
            api.guilds.get(str(guild))
        api.guilds.get("2")
        self.assertEqual(len(self.server.came), 101)
        api.guilds.get("1")
        self.assertEqual(len(self.server.came), 102)

    def test_a_picture_of_a_player_is_not_kept_and_pushes_out_nothing(self) -> None:
        picture = {"headers": KEPT, "base64": "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGP438AAAAQBAYDFKhhdAAAAAElFTkSuQmCC"}
        api = self.client(*[A_GUILD | {"headers": KEPT}] * 100, picture, key="platform_secret_only-for-this-test")
        for guild in range(1, 101):
            api.guilds.get(str(guild))
        api.player_pictures.get("one")
        api.guilds.get("1")
        self.assertEqual(len(self.server.came), 101)

    def test_a_time_can_be_a_datetime(self) -> None:
        api = self.client(*[{"body": {"data": [], "next": None}}] * 2)
        time_there = datetime(2026, 12, 25, 20, tzinfo=timezone(timedelta(hours=2)))
        api.territories.at(time_there)
        list(api.territories.changes(from_=time_there, to="2026-12-26"))
        self.assertEqual([request["query"] for request in self.server.came], [
            {"at": "2026-12-25T18:00:00Z"},
            {"from": "2026-12-25T18:00:00Z", "to": "2026-12-26", "limit": "1000"},
        ])

    def test_half_a_character_is_sent_as_a_question_mark(self) -> None:
        self.client({"body": {}}).shared_items.read("\U000f0003\udb80")
        self.assertEqual(self.server.came[0]["query"], {"item": "\U000f0003?"})

    def test_settings_that_make_no_sense_are_refused(self) -> None:
        settings: list[dict[str, Any]] = [
            {"longest_wait": -1}, {"longest_wait": float("nan")}, {"longest_wait": 60_000}, {"timeout": 0}, {"timeout": 30_000}, {"more_tries": 3}, {"more_tries": 0.5},
        ]
        for one in settings:
            with self.subTest(one), self.assertRaises(ValueError):
                Client(**one)

    def test_an_advert_to_draw_needs_an_item(self) -> None:
        with self.assertRaisesRegex(ValueError, "needs an item"):
            self.client().item_pictures.advert({"type": "sell", "priceKind": "open"})
        self.assertEqual(self.server.came, [])

    def test_the_types_know_which_adverts_can_be_drawn(self) -> None:
        # mypy checks this. It says so when it no longer refuses one of the last three.
        adverts: list[AdvertToDraw] = [
            {"item": {"kind": "gear", "id": "Warp"}, "type": "sell", "priceKind": "open"},
            {"sharedItem": "\U000f0003", "type": "sell", "done": True, "price": 64},
            {"item": {"kind": "gear", "id": "Warp"}, "type": "sell", "price": 64},  # type: ignore[list-item]
            {"item": {"kind": "gear", "id": "Warp"}, "priceKind": "open"},  # type: ignore[list-item]
            {"item": {"kind": "gear", "id": "Warp"}, "type": "sell", "done": True, "priceKind": "fixed", "price": 64},  # type: ignore[list-item]
        ]
        self.assertEqual(len(adverts), 5)

    def test_an_error_can_go_to_another_process(self) -> None:
        error = pickle.loads(pickle.dumps(LimitError("/errors#too-many-requests", 429, "Wait", "an-id", 5)))
        self.assertIsInstance(error, ApiError)
        self.assertEqual((str(error), error.request_id, error.seconds), ("Wait", "an-id", 5))


if __name__ == "__main__":
    unittest.main()
