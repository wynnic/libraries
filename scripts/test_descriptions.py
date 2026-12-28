import copy
import json
import tempfile
import unittest
from pathlib import Path
from typing import Any

import descriptions

GEAR = {"type": "object", "properties": {"example": {"type": "string", "example": "Idol"}, "level": {"type": "integer"}}, "required": ["level"]}
EMPTY: dict[str, Any] = {"paths": {}, "components": {"schemas": {}}}
DATA: dict[str, Any] = {
    "info": {"title": "Files"},
    "paths": {"/items/v1/{version}/gear.json": {"get": {"operationId": "getGear", "responses": {"200": {"description": "OK", "content": {}}}}}},
    "components": {"schemas": {"Gear": GEAR}},
}


class Descriptions(unittest.TestCase):
    def about(self, change: Any) -> str:
        now = copy.deepcopy(DATA)
        change(now)
        return descriptions.pull_request({"api": EMPTY, "data": DATA}, {"api": EMPTY, "data": now})

    def test_a_copy_has_no_examples_but_every_field(self) -> None:
        with tempfile.TemporaryDirectory() as folder:
            file = Path(folder, "openapi.json")
            file.write_text(json.dumps(DATA))
            copied = descriptions.fetch(file.as_uri())
            self.assertEqual(copied["components"]["schemas"]["Gear"]["properties"], {"example": {"type": "string"}, "level": {"type": "integer"}})
            self.assertNotIn("info", copied)
            file.write_text(json.dumps(EMPTY))
            with self.assertRaisesRegex(ValueError, "describes nothing"):
                descriptions.fetch(file.as_uri())

    def test_it_names_what_is_new_and_what_changed(self) -> None:
        def change(now: Any) -> None:
            gear = now["components"]["schemas"]["Gear"]
            gear["properties"] |= {"tier": {"type": "string"}, "level": {"type": "number"}}
            now["components"]["schemas"]["Pet"] = GEAR
            now["paths"]["/pets/v1/{version}/pets.json"] = now["paths"]["/items/v1/{version}/gear.json"]

        text = self.about(change)
        self.assertIn("## New in the data files\n\n- `GET /pets/v1/{version}/pets.json`\n- `Gear.tier`\n- `Pet`\n\n", text)
        self.assertIn("## Changed in the data files\n\n- `Gear.level`\n\n", text)
        self.assertNotIn("WARNING", text)

    def test_it_warns_when_something_goes_away(self) -> None:
        text = self.about(lambda now: now["components"]["schemas"]["Gear"]["properties"].pop("level"))
        self.assertTrue(text.startswith("feat!: "))
        self.assertIn("[!WARNING]", text)
        self.assertIn("## Gone from the data files\n\n- `Gear.level`\n", text)

    def test_it_says_when_only_explanations_changed_or_nothing(self) -> None:
        self.assertIn("Only explanations", self.about(lambda now: now["components"]["schemas"]["Gear"].update(description="Weapons")))
        self.assertIn("Close this", self.about(lambda now: None))


if __name__ == "__main__":
    unittest.main()
