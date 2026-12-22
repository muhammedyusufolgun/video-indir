"""Offline regression test for compressed HTTP responses (yt-dlp issue #15017)."""
import gzip
import hashlib
import logging
import pathlib
import subprocess
import sys
import threading
import zlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

engine = pathlib.Path(sys.argv[1]).resolve()
assert hashlib.sha256(engine.read_bytes()).hexdigest() == "64dc23fcd1838b1c085d20b4e60c63add7d8847f93348f58f28dc91ddf9a07cf"
assert subprocess.check_output([sys.executable, str(engine), "--version"], text=True).strip() == "2026.12.12"
sys.path.insert(0, str(engine))
from yt_dlp.networking._urllib import UrllibRH
from yt_dlp.networking.common import Request

BODY = b'<html><video src="/video.mp4"></video></html>'
class Fixture(BaseHTTPRequestHandler):
    def do_GET(self):
        encoding = self.path.strip("/")
        data = {"gzip": gzip.compress(BODY), "deflate": zlib.compress(BODY)}.get(encoding, BODY)
        self.send_response(200)
        if encoding in {"gzip", "deflate"}:
            self.send_header("Content-Encoding", encoding)
        self.send_header("Content-Type", "text/html")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)
    def log_message(self, *_):
        pass

with ThreadingHTTPServer(("127.0.0.1", 0), Fixture) as server:
    thread = threading.Thread(target=server.serve_forever, daemon=True)
    thread.start()
    try:
        with UrllibRH(logger=logging.getLogger("regression"), proxies={}) as handler:
            for encoding in ("identity", "gzip", "deflate"):
                url = f"http://127.0.0.1:{server.server_address[1]}/{encoding}"
                response = handler.send(Request(url))
                try:
                    assert response.read(512) == BODY, encoding
                    assert response.read(0) == b"", encoding
                    assert response.read() == b"", encoding
                finally:
                    response.close()
                print(f"PASS {encoding}: partial read followed by full read")
    finally:
        server.shutdown()
        thread.join()
print("PASS: verified version and known closed-file regression.")
