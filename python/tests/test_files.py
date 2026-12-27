import json
import re
import tempfile
import unittest
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha256
from pathlib import Path
from typing import Any

from placeholder import Client
from stand_in import StandIn

DESCRIPTION = Path(__file__).parents[2] / "descriptions/data.json"
VERSION = "1.0-aaaaaaaa"
OTHER_NAMES = {"pools": "loot_pools", "history-before-wynn-2": "history_before_wynn2"}


def manifest(file: str) -> dict[str, Any]:
    return {"body": {"current": VERSION, "files": [{"path": f"{VERSION}/{file}", "sha256": sha256(b"[]").hexdigest()}]}}


class FilesTest(unittest.TestCase):
    def setUp(self) -> None:
        self.server = StandIn()
        self.addCleanup(self.server.close)
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.folder = Path(folder.name)

    def client(self, folder: Path | None = None) -> Client:
        return Client(data_address=self.server.addresses["data"], folder=folder)

    def test_every_published_data_file_has_a_method(self) -> None:
        published = [path for path in json.loads(DESCRIPTION.read_text("utf-8"))["paths"] if not re.search(r"/manifest\.json$|^/index\.json$|^/months/", path)]
        self.assertTrue(published)
        for path in published:
            with self.subTest(path):
                dataset, file = path.split("/")[1], Path(path).stem
                method = OTHER_NAMES.get(file, file.replace("-", "_"))
                self.server.came.clear()
                self.server.expected = [{"answer": manifest(f"{file}.json")}] * ("{version}" in path) + [{"answer": {"text": "[]"}}]
                self.assertEqual(getattr(self.client().files, method)(*[dataset] * (method == "changelog")), [])
                self.assertEqual(self.server.came[-1]["path"], path.replace("{version}", VERSION))

    def test_many_threads_fetch_a_file_once(self) -> None:
        self.server.expected = [{"answer": manifest("gear.json")}, {"answer": {"text": "[]", "delay": 0.1}}]
        api = self.client()
        with ThreadPoolExecutor(20) as threads:
            results = list(threads.map(lambda _: api.files.gear(), range(200)))
        self.assertTrue(all(result is results[0] for result in results))
        self.assertEqual(len(self.server.came), 2)

    def test_two_programs_can_share_a_folder_and_a_damaged_file_in_it_is_fetched_again(self) -> None:
        listed, gear = {"answer": manifest("gear.json")}, {"answer": {"text": "[]", "delay": 0.05}}
        self.server.expected = [listed, listed, gear, gear, listed, gear]
        with ThreadPoolExecutor() as threads:
            both = [threads.submit(self.client(self.folder).files.gear) for _ in range(2)]
            self.assertEqual([one.result() for one in both], [[], []])
        self.assertEqual(list(self.folder.rglob("*.unfinished")), [])
        (self.folder / f"items/v1/{VERSION}/gear.json").write_text('[{"id":')

        self.assertEqual(self.client(self.folder).files.gear(), [])
        self.assertEqual(len(self.server.came), 6)

    def test_a_folder_that_cannot_be_written_does_no_harm(self) -> None:
        no_folder = self.folder / "a-file"
        no_folder.touch()
        self.server.expected = [{"answer": manifest("gear.json")}, {"answer": {"text": "[]"}}]
        self.assertEqual(self.client(no_folder).files.gear(), [])

    def test_a_version_that_is_no_version_is_refused_before_anything_is_asked(self) -> None:
        with self.assertRaises(ValueError):
            self.client().files.gear(version="../..")
        self.assertEqual(self.server.came, [])


if __name__ == "__main__":
    unittest.main()
