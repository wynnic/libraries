"""Passes requests on to the test systems, once each, and prints who asked. /slow8/... answers after 8 seconds."""
import http.server, re, time, urllib.request

kept = {}


class StandIn(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        wait, path = re.fullmatch(r"(?:/slow(\d+))?(/.*)", self.path).groups()
        print(time.strftime("%T"), self.path, self.headers["User-Agent"], flush=True)
        time.sleep(int(wait or 0))
        if path not in kept:
            host = "api-test" if path.startswith("/guilds/") else "data-test"
            with urllib.request.urlopen(f"https://{host}.scyu.dev{path}") as answer:
                kept[path] = answer.read()
        self.send_response(200)
        self.send_header("Content-Length", str(len(kept[path])))
        self.end_headers()
        self.wfile.write(kept[path])


http.server.ThreadingHTTPServer(("127.0.0.1", 47206), StandIn).serve_forever()
