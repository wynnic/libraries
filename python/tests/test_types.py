import sys
import unittest
from pathlib import Path
from typing import Any

sys.path.append(str(Path(__file__).parents[1] / "scripts"))

from write_types import all_types, types_of


class TypesTest(unittest.TestCase):
    def test_the_committed_types_are_what_the_descriptions_give(self) -> None:
        for file, types in all_types().items():
            self.assertEqual(file.read_text("utf-8"), types, 'Run "uv run scripts/write_types.py"')

    def test_values_that_can_grow_are_plain_text(self) -> None:
        advert = {"type": "object", "properties": {"kind": {"type": "string", "enum": ["sell", "buy"], "x-extensible-enum": True}}, "required": ["kind"]}
        self.assertIn("kind: str\n", types_of({"components": {"schemas": {"Advert": advert}}}))

    def test_the_writer_stops_at_an_answer_without_a_name(self) -> None:
        answer: dict[str, Any] = {"content": {"application/json": {"schema": {"type": "object", "properties": {}}}}}
        description = {"paths": {"/new/v1": {"get": {"operationId": "getNew", "responses": {"200": answer}}}}, "components": {"schemas": {}}}
        with self.assertRaisesRegex(ValueError, "getNew"):
            types_of(description)


if __name__ == "__main__":
    unittest.main()
