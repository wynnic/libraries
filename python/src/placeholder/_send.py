import socket
import threading
from collections.abc import Callable
from concurrent.futures import Future
from contextlib import suppress
from email.message import Message
from functools import cache
from gzip import decompress
from http.client import HTTPConnection
from typing import IO, Any, NamedTuple
from urllib.error import HTTPError, URLError
from urllib.parse import urlsplit
from urllib.request import AbstractHTTPHandler, HTTPHandler, HTTPRedirectHandler, HTTPSHandler, OpenerDirector, Request, build_opener

from ._share import wait_for


class Response(NamedTuple):
    status: int
    headers: Message
    body: bytes


def send(request: Request, timeout: float) -> Response:
    """
    It runs in a thread of its own, because a timeout of `urllib` starts again with every part that arrives,
    and because nothing else can end it. Raises `TimeoutError`, or what went wrong.
    """
    line = _Line()
    result: Future[Response] = Future()
    threading.Thread(target=_exchange, args=(request, timeout, line, result), name="placeholder", daemon=True).start()
    try:
        if not wait_for(result, timeout):
            raise TimeoutError
        return result.result()
    finally:
        line.cut()


class _Line:
    """The connection of one request, so that another thread can end it."""

    def __init__(self) -> None:
        self._socket: socket.socket | None = None
        self._is_cut = False

    def connected(self, to: socket.socket) -> None:
        self._socket = to
        if self._is_cut:
            self.cut()

    def cut(self) -> None:
        self._is_cut = True
        if self._socket:
            with suppress(OSError):
                socket.socket.shutdown(self._socket, socket.SHUT_RDWR)


_here = threading.local()


def _exchange(request: Request, timeout: float, line: _Line, result: Future[Response]) -> None:
    _here.line = line
    try:
        try:
            response = _opener().open(request, timeout=timeout)
        except HTTPError as refused:
            response = refused
        with response:
            body = response.read()
        if response.headers.get("Content-Encoding", "").lower() == "gzip":
            body = decompress(body)
        result.set_result(Response(response.status, response.headers, body))
    except Exception as error:
        cause = error.reason if isinstance(error, URLError) and isinstance(error.reason, Exception) else error
        # The functions on the way have the headers with the key in their variables, and some tools report those.
        cause.__cause__ = cause.__context__ = None
        result.set_exception(cause.with_traceback(None))


class _OnLine(AbstractHTTPHandler):
    def do_open(self, http_class: Callable[..., HTTPConnection], req: Request, **options: Any) -> Any:
        def connection(host: str, **more: Any) -> HTTPConnection:
            made = http_class(host, **more)
            connect = made.connect

            def connect_and_tell() -> None:
                connect()
                _here.line.connected(made.sock)

            made.connect = connect_and_tell  # type: ignore[method-assign]
            return made

        return super().do_open(connection, req, **options)


class _Http(_OnLine, HTTPHandler):
    pass


class _Https(_OnLine, HTTPSHandler):
    pass


class _Redirects(HTTPRedirectHandler):
    def redirect_request(self, req: Request, fp: IO[bytes], code: int, msg: str, headers: Any, newurl: str) -> Request | None:
        """Never from https to http."""
        if urlsplit(newurl).scheme not in ("https", req.type):
            return None
        return super().redirect_request(req, fp, code, msg, headers, newurl)


@cache
def _opener() -> OpenerDirector:
    return build_opener(_Http, _Https, _Redirects)
