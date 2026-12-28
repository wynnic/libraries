"""Fetches the descriptions of the API and of the data files again, and prints a pull request about what changed.

The first line is its title. With two addresses, it reads the API's and the data files' description from there.
"""

import argparse
import json
import re
import subprocess
import urllib.request
from collections.abc import Iterator
from pathlib import Path
from typing import Any

ROOT = Path(__file__).parents[1]
FILES = {"api": "descriptions/api.json", "data": "descriptions/data.json"}
# These hold today's data, the server's address or texts for the docs, and nothing that a library is made from.
LEFT_OUT = ("example", "examples", "x-codeSamples", "servers", "tags", "info")
MOST_LINES = 100
Parts = dict[tuple[str, str], str]


def without(value: Any, words: tuple[str, ...], in_names: bool = False) -> Any:
    """In `properties` and the like, the keys are names from the API and no words of the description."""
    if isinstance(value, list):
        return [without(one, words) for one in value]
    if not isinstance(value, dict):
        return value
    return {
        key: without(inner, words, not in_names and key in ("properties", "schemas", "paths"))
        for key, inner in value.items()
        if in_names or key not in words
    }


def address_of(kind: str) -> str:
    about = (ROOT / "typescript/src/about.ts").read_text("utf-8")
    found = re.search(rf"{kind.upper()}_ADDRESS = '(.+)'", about)
    assert found, f"about.ts has no address for {kind}"
    return f"{found[1]}/openapi.json"


def fetch(address: str) -> Any:
    with urllib.request.urlopen(address, timeout=30) as answer:
        description = json.load(answer)
    if not description.get("paths") or not description["components"]["schemas"]:
        raise ValueError(f"{address} describes nothing")
    return without(description, LEFT_OUT)


def parts_of(description: Any) -> Parts:
    """What a program can notice: each request and type, and what is inside it."""
    parts: Parts = {}

    def add(owner: str, inside: str, *what: Any) -> None:
        parts[owner, inside] = json.dumps(without(list(what), ("description", *LEFT_OUT)), sort_keys=True)

    for path, operations in description["paths"].items():
        for method, operation in operations.items():
            owner = f"{method.upper()} {path}"
            answer = operation["responses"].get("200", {}).get("content")
            add(owner, "", operation.get("operationId"), operation.get("security"), answer)
            for parameter in operation.get("parameters", []):
                add(owner, f" with {parameter['name']}", parameter)
    for name, schema in description["components"]["schemas"].items():
        fields = schema.get("properties", {})
        add(name, "", {key: value for key, value in schema.items() if key not in ("properties", "required")})
        for field, value in fields.items():
            add(name, f".{field}", value, field in schema.get("required", []))
    return parts


def section(title: str, places: list[tuple[str, str]]) -> Iterator[str]:
    names = [f"- `{owner}{inside}`" for owner, inside in places if not inside or (owner, "") not in places]
    if names:
        yield from (f"## {title}", "", *names[:MOST_LINES])
        if len(names) > MOST_LINES:
            yield f"- and {len(names) - MOST_LINES} more"
        yield ""


def pull_request(before: dict[str, Any], now: dict[str, Any]) -> str:
    gone: list[str] = []
    new: list[str] = []
    changed: list[str] = []
    for kind, name in (("api", "API"), ("data", "data files")):
        old, fresh = parts_of(before[kind]), parts_of(now[kind])
        gone += section(f"Gone from the {name}", [part for part in old if part not in fresh])
        new += section(f"New in the {name}", [part for part in fresh if part not in old])
        changed += section(f"Changed in the {name}", [part for part in fresh if part in old and old[part] != fresh[part]])
    title = "feat: write the types from the new descriptions"
    lines = []
    if gone:
        title = "feat!: write the types from descriptions that take something away"
        lines = [
            "> [!WARNING]",
            "> **This takes something away.** Perhaps an older version of the API or of the data files is running. Then don't merge this, but leave it open.",
            "",
        ]
    lines += gone + new + changed
    if before == now:
        lines = ["The descriptions are the same as on `main` again. Close this.", ""]
    elif not lines:
        lines = ["Only explanations changed.", ""]
    lines += [
        'Choose "Approve workflows to run" below to start the checks, also after each update.',
        "If they name a dataset or a file without a method, add the method in this branch. The next update keeps your commits.",
    ]
    return "\n".join([title, *lines])


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("addresses", nargs="*", default=[address_of(kind) for kind in FILES], metavar="address")
    parser.add_argument("--against", default="HEAD", help="the commit to compare with")
    options = parser.parse_args()
    if len(options.addresses) != len(FILES):
        parser.error("give both addresses, or none")

    now = {kind: fetch(address) for kind, address in zip(FILES, options.addresses)}
    before = {
        kind: json.loads(subprocess.run(["git", "show", f"{options.against}:{file}"], cwd=ROOT, check=True, capture_output=True).stdout)
        for kind, file in FILES.items()
    }
    for kind, file in FILES.items():
        (ROOT / file).write_text(json.dumps(now[kind], indent=2, ensure_ascii=False) + "\n", "utf-8")
    print(pull_request(before, now))


if __name__ == "__main__":
    main()
