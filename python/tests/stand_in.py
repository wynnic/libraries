import base64
import json
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from threading import Lock, Thread
from typing import Any
from urllib.parse import parse_qsl, urlsplit

NAMELESS = "Python-urllib/"
NOTHING_LEFT = {"answer": {"status": 500, "text": "The case has no answer for this request."}}


class Server(ThreadingHTTPServer):
    daemon_threads = True

    def handle_error(self, request: Any, client_address: Any) -> None:
        """The library hangs up when an answer takes too long, and that is no error here."""


class StandIn:
    """Listens at three addresses and answers the first request with the first answer, and so on."""

    def __init__(self) -> None:
        self.expected: list[dict[str, Any]] = []
        self.came: list[dict[str, Any]] = []
        self.waits: list[float] = []
        """Seconds between each request and the one before it."""
        self._last = time.monotonic()
        self._lock = Lock()
        self._servers: list[Server] = []
        self.addresses = {to: self._listen(to) for to in ("api", "data", "elsewhere")}

    def close(self) -> None:
        for server in self._servers:
            server.shutdown()
            server.server_close()

    def _listen(self, to: str) -> str:
        stand_in = self

        class Handler(BaseHTTPRequestHandler):
            def do_GET(self) -> None:
                give(self, stand_in._next(to, self))

            def log_message(self, *_: Any) -> None:
                pass

        server = Server(("127.0.0.1", 0), Handler)
        self._servers.append(server)
        Thread(target=server.serve_forever, args=(0.01,), daemon=True).start()
        return f"http://127.0.0.1:{server.server_port}"

    def _next(self, to: str, request: BaseHTTPRequestHandler) -> dict[str, Any]:
        with self._lock:
            now = time.monotonic()
            self.waits.append(now - self._last)
            self._last = now
            index = len(self.came)
            expected = self.expected[index] if index < len(self.expected) else NOTHING_LEFT
            url = urlsplit(request.path)
            headers = {name: request.headers[name] for name in expected.get("headers", {})}
            if (headers.get("User-Agent") or "").startswith(NAMELESS):
                headers["User-Agent"] = None
            self.came.append({"to": to, "path": url.path, "query": dict(parse_qsl(url.query, True)), "headers": headers})
            answer: dict[str, Any] = expected["answer"]
            return answer


def give(request: BaseHTTPRequestHandler, answer: dict[str, Any]) -> None:
    time.sleep(answer.get("delay", 0))
    if answer.get("drop"):
        return
    if "base64" in answer:
        body = base64.b64decode(answer["base64"])
    else:
        body = (answer["text"] if "text" in answer else json.dumps(answer.get("body"))).encode()
    request.send_response(answer.get("status", 200))
    headers = {"Content-Type": "application/json"} if "body" in answer else {}
    for name, value in (headers | answer.get("headers", {})).items():
        request.send_header(name, value)
    request.end_headers()
    request.wfile.write(body)
