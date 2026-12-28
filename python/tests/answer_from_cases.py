"""Runs an example of the README. The API then answers as it does in the shared cases, and nothing goes out."""

import json
import runpy
import sys
from email.message import Message
from io import BytesIO
from pathlib import Path
from typing import Any
from urllib.parse import parse_qsl, urlsplit
from urllib.request import OpenerDirector, Request
from urllib.response import addinfourl

cases = [json.loads(file.read_text("utf-8")) for file in sorted((Path(__file__).parents[2] / "cases").glob("*.json"))]


def goes_badly(case: dict[str, Any]) -> bool:
    return any("fails" in call for step in case.get("calls", []) for call in (step if isinstance(step, list) else [step]))


requests = [request for case in sorted(cases, key=goes_badly) for request in case.get("requests", [])]
# An example gets an ordinary answer where a case has one, and not the busy one before it.
requests.sort(key=lambda request: request["answer"].get("status", 200) != 200)


def answer(_: OpenerDirector, request: Request, **options: Any) -> addinfourl:
    url = urlsplit(request.full_url)
    for one in requests:
        if one["path"] == url.path and one.get("query", {}) == dict(parse_qsl(url.query)):
            given = one["answer"]
            body = given["text"] if "text" in given else json.dumps(given.get("body"))
            return addinfourl(BytesIO(body.encode()), Message(), request.full_url, given.get("status", 200))
    raise LookupError(f"No case has {request.full_url}")


OpenerDirector.open = answer  # type: ignore[method-assign, assignment]
runpy.run_path(sys.argv[1], run_name="__main__")
