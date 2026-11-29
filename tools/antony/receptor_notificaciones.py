"""Authenticated, loopback-only HTTP sink for demonstration alerts. No SMS is sent."""
import argparse
import hmac
import json
import pathlib
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


def serve(config_file, port=8091):
    private = pathlib.Path(config_file).resolve().parent
    config = json.loads(pathlib.Path(config_file).read_text(encoding="utf-8-sig"))
    token = config["demo_notification_token"]
    if not isinstance(token, str) or not token.strip():
        raise ValueError("A nonempty private demo notification token is required")
    receipts_file = private / "notification-receipts.jsonl"
    lock = threading.Lock()

    class Handler(BaseHTTPRequestHandler):
        def setup(self):
            super().setup()
            self.connection.settimeout(5)

        def log_message(self, *_):
            pass  # Never log authorization headers or private payloads.

        def reply(self, status, body):
            data = json.dumps(body).encode()
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)

        def authorized(self):
            return hmac.compare_digest(self.headers.get("Authorization", "").encode(), ("Bearer " + token).encode())

        def read_body(self):
            # Spring's streaming JSON converter sends HTTP/1.1 chunked bodies.
            # Bound both forms and reject ambiguous framing rather than treating
            # a valid streaming request as an empty notification.
            transfer = self.headers.get("Transfer-Encoding", "").lower()
            if transfer:
                if transfer != "chunked" or self.headers.get("Content-Length") is not None:
                    raise ValueError("Ambiguous request framing")
                chunks = []
                total = 0
                while True:
                    line = self.rfile.readline(130)
                    if not line.endswith(b"\r\n") or len(line) > 128:
                        raise ValueError("Invalid chunk framing")
                    length = int(line.split(b";", 1)[0], 16)
                    if length < 0 or total + length > 8192:
                        raise ValueError("Notification too large")
                    if length == 0:
                        trailer_bytes = 0
                        while True:
                            trailer = self.rfile.readline(2050)
                            trailer_bytes += len(trailer)
                            if not trailer.endswith(b"\r\n") or trailer_bytes > 2048:
                                raise ValueError("Invalid trailer")
                            if trailer == b"\r\n":
                                return b"".join(chunks)
                    part = self.rfile.read(length)
                    if len(part) != length or self.rfile.read(2) != b"\r\n":
                        raise ValueError("Truncated chunk")
                    chunks.append(part)
                    total += length
            length = int(self.headers.get("Content-Length", "0"))
            if not 0 < length <= 8192:
                raise ValueError("Invalid notification length")
            return self.rfile.read(length)

        def do_GET(self):
            if self.path == "/health":
                return self.reply(200, {"service": "molinex-local-notification-demo"})
            if self.path != "/receipts":
                return self.reply(404, {})
            if not self.authorized():
                return self.reply(401, {})
            with lock:
                values = [json.loads(line) for line in receipts_file.read_text(encoding="utf-8").splitlines()] if receipts_file.exists() else []
            self.reply(200, values)

        def do_POST(self):
            if self.path != "/alerts":
                return self.reply(404, {})
            if not self.authorized():
                # Drain a bounded request before closing, so Windows can deliver
                # the 401 response instead of resetting a socket with unread data.
                try:
                    self.read_body()
                except (ValueError, OSError):
                    pass
                return self.reply(401, {})
            try:
                value = json.loads(self.read_body())
                if set(value) != {"alertId", "anomalyId", "priority", "generatedAt"}:
                    return self.reply(400, {})
                if any(type(value[key]) is not int or value[key] <= 0 for key in ("alertId", "anomalyId")):
                    return self.reply(400, {})
                if value["priority"] not in {"LOW", "MEDIUM", "HIGH", "CRITICAL"} or not isinstance(value["generatedAt"], str):
                    return self.reply(400, {})
                with lock:
                    existing = [json.loads(line) for line in receipts_file.read_text(encoding="utf-8").splitlines()] if receipts_file.exists() else []
                    if not any(row["alertId"] == value["alertId"] for row in existing):
                        with receipts_file.open("a", encoding="utf-8") as output:
                            output.write(json.dumps(value) + "\n")
                self.reply(200, {"received": True, "alertId": value["alertId"]})
            except (ValueError, TypeError, KeyError):
                self.reply(400, {})

    ThreadingHTTPServer(("127.0.0.1", port), Handler).serve_forever()


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--config", required=True)
    parser.add_argument("--port", type=int, default=8091)
    args = parser.parse_args()
    serve(args.config, args.port)
