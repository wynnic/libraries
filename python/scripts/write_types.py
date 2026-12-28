import json
import subprocess
import sys
from pathlib import Path
from typing import Any

from write_async import async_client

HERE = Path(__file__).parents[1]
DESCRIPTIONS = HERE.parent / "descriptions"
Description = dict[str, Any]


def read(name: str) -> Description:
    description: Description = json.loads((DESCRIPTIONS / name).read_text("utf-8"))
    return description


def types_of(description: Description, header: str = "") -> str:
    """One type for each schema. Every answer has to be one of them, so that no name is made up here."""
    for operation in (one for path in description.get("paths", {}).values() for one in path.values()):
        answer = operation["responses"].get("200", {}).get("content", {}).get("application/json", {}).get("schema")
        if answer and "$ref" not in answer and answer.get("format") != "binary":
            raise ValueError(f"The answer of {operation['operationId']} has no name")
    only_types = {"openapi": "3.1.0", "info": {"title": "", "version": ""}, "paths": {}, "components": description["components"]}
    options = [
        *("--input-file-type", "openapi", "--output-model-type", "typing.TypedDict", "--target-python-version", "3.11"),
        # New values can appear at any time, so a list of them stays plain text.
        "--ignore-enum-constraints",
        # An inner object is named after the one around it, so that a new object never changes the name of another one.
        *("--naming-strategy", "parent-prefixed", "--formatters", "builtin", "--custom-file-header", header),
        *("--use-schema-description", "--use-field-description", "--use-single-line-docstring"),
    ]
    writer = [sys.executable, "-m", "datamodel_code_generator", *options]
    return subprocess.run(writer, input=json.dumps(only_types), capture_output=True, check=True, encoding="utf-8").stdout


def written(name: str, description: Description) -> str:
    return types_of(description, f"# Written by scripts/write_types.py from descriptions/{name}. Don't change it by hand.")


def all_types() -> dict[Path, str]:
    package = HERE / "src/placeholder"
    # Most of its answers are lists, which need no name.
    named = {"components": read("data.json")["components"]}
    return {
        package / "live.py": written("api.json", read("api.json")),
        package / "data.py": written("data.json", named),
        package / "_async_client.py": async_client(),
    }


if __name__ == "__main__":
    for file, types in all_types().items():
        file.write_text(types, "utf-8")
