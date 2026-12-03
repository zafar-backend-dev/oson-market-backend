"""Local Brevo test double supporting the Java client's chunked requests."""
import json
import queue
import re
import threading
from contextlib import contextmanager
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


@contextmanager
def recovery_mailbox():
    messages = queue.Queue()

    class Handler(BaseHTTPRequestHandler):
        def log_message(self, *_):
            pass

        def body(self):
            limit = 128 * 1024
            if self.headers.get("Transfer-Encoding", "").lower() == "chunked":
                data = bytearray()
                while True:
                    size = int(self.rfile.readline(128).split(b";", 1)[0], 16)
                    if not size:
                        return bytes(data)
                    if size < 0 or len(data) + size > limit:
                        raise ValueError("Invalid chunk size")
                    data.extend(self.rfile.read(size))
                    if self.rfile.read(2) != b"\r\n":
                        raise ValueError("Invalid chunk delimiter")
            size = int(self.headers["Content-Length"])
            if not 0 <= size <= limit:
                raise ValueError("Invalid body size")
            return self.rfile.read(size)

        def do_POST(self):
            if self.path != "/smtp/email":
                self.send_error(404)
                return
            self.connection.settimeout(5)
            try:
                payload = json.loads(self.body())
                recipients = [item["email"] for item in payload["to"]]
                if len(recipients) != 1 or not recipients[0].endswith("@example.test"):
                    raise ValueError("Synthetic recipients only")
                codes = re.findall(r"(?<!\d)\d{6}(?!\d)", payload["textContent"])
                code, = set(codes)
                if code not in payload["htmlContent"]:
                    raise ValueError("Code missing from HTML")
            except (KeyError, ValueError, TypeError, OSError):
                self.send_error(400)
                return
            messages.put(code)
            body = b'{"messageId":"local-recovery-test"}'
            self.send_response(201)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

    with ThreadingHTTPServer(("127.0.0.1", 0), Handler) as server:
        if server.server_port in {8410, 8411, 8430}:
            raise RuntimeError("Reserved service port")
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            yield f"http://127.0.0.1:{server.server_port}", lambda: messages.get(timeout=5)
        finally:
            server.shutdown()
            thread.join()
