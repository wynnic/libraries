"""Writes the async client from the plain one, so that both always have the same methods."""

import ast
from pathlib import Path

PACKAGE = Path(__file__).parents[1] / "src/wynnic"

HEADER = '''# Written by scripts/write_types.py from _client.py and _files.py. Don't change it by hand.

from datetime import datetime
from os import PathLike

from . import _client, _files, data, live
from ._about import API_ADDRESS, DATA_ADDRESS
from ._background import AsyncChangesSince, AsyncPages, Closes, Subject
from ._client import AdvertToDraw, MapNow
from ._files import Dataset
'''

CLIENT = '''

class AsyncClient(Closes):
    """
    The same as `Client`, for a program with `async`, such as a bot. Make one and use it everywhere.
    While a call waits, your program and its other calls go on. `await close()` when you are done, or use `async with`.
    """

'''

FOLLOW = """        `await` gives this one page. `async for` gives it and all later pages, and does the asking and the waiting.
        Save the `next` of a page once you are done with it, and go on from there after a restart. If your program ends before that, the same page comes again.
        An error ends the loop. Begin a new one then, from your place, or from the map now if we don't know that place any more. Run one loop on your server, and not one for each visitor of a web page.
"""


def async_client() -> str:
    subjects, client = "", ""
    for module in ("_client", "_files"):
        source = (PACKAGE / f"{module}.py").read_text("utf-8")
        for one in ast.parse(source).body:
            if not isinstance(one, ast.ClassDef):
                continue
            methods = [part for part in one.body if isinstance(part, ast.FunctionDef)]
            if one.name == "Client":
                client = _client(methods[0], source)
            elif public := [method for method in methods if not method.name.startswith("_")]:
                written = [_method(method, source) for method in public]
                subjects += f"\n\nclass {one.name}(Subject[{module}.{one.name}]):\n" + "\n".join([*_explanation(one, source), *written])
    return HEADER + subjects + CLIENT + client


def _client(init: ast.FunctionDef, source: str) -> str:
    subjects = [
        (to.attr, made.func.id)
        for line in init.body
        if isinstance(line, ast.Assign) and isinstance(made := line.value, ast.Call) and isinstance(made.func, ast.Name)
        for to in line.targets
        if isinstance(to, ast.Attribute)
    ]
    body = [
        "super().__init__()",
        f"plain = _client.Client({_passed_on(init)})",
        *(f"self.{name} = {kind}(self._background, plain.{name})" for name, kind in subjects),
    ]
    return _head(init, source) + "".join(_explanation(init, source)) + "".join(f"        {line}\n" for line in body)


def _method(method: ast.FunctionDef, source: str) -> str:
    head, explanation = _head(method, source), "".join(_explanation(method, source))
    call = f"self._plain.{method.name}"
    gives = ast.unparse(method.returns) if method.returns else ""
    if gives.startswith("Pages["):
        head = head.replace("-> Pages[", "-> AsyncPages[")
        body = f"return AsyncPages(self._background, {call}({_passed_on(method)}))"
    elif gives == "ChangesSince":
        head = head.replace("-> ChangesSince:", "-> AsyncChangesSince:")
        end = explanation.rindex('        """')
        explanation = explanation[:end] + FOLLOW + explanation[end:]
        body = f"return AsyncChangesSince(self._background, lambda place: {call}({_passed_on(method)}), place)"
    else:
        head = head.replace("def ", "async def ", 1)
        body = f"return await self._background.run(lambda: {call}({_passed_on(method)}))"
    return f"{head}{explanation}        {body}\n"


def _head(method: ast.FunctionDef, source: str) -> str:
    return _lines(source, method.lineno, method.body[0].lineno - 1)


def _explanation(of: ast.FunctionDef | ast.ClassDef, source: str) -> list[str]:
    return [_lines(source, of.body[0].lineno, of.body[0].end_lineno)] if ast.get_docstring(of) else []


def _lines(source: str, first: int, last: int | None) -> str:
    return "".join(source.splitlines(keepends=True)[first - 1 : last])


def _passed_on(method: ast.FunctionDef) -> str:
    given = method.args
    if given.vararg or given.kwarg:
        raise ValueError(f"{method.name} takes any number of arguments, and this script can't pass them on")
    in_order = [one.arg for one in (*given.posonlyargs, *given.args) if one.arg != "self"]
    return ", ".join([*in_order, *(f"{one.arg}={one.arg}" for one in given.kwonlyargs)])
