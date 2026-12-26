"""Private systemd socket behind Caddy. No background timer or player database."""
import json
import os
import re
import socket
import time
from http.server import BaseHTTPRequestHandler

PATH = "/kryns-makros/v1"
LIMIT = 256
TTL = 720
FILE = "/run/kryns-phoenix/live.json"
REQUEST = re.compile(rb"([+-])([0-9a-f]{32})([0-9a-f]{32})")


def update(data):
    match = REQUEST.fullmatch(data)
    if not match:
        return 400, b""
    action, player, session = (field.decode("ascii") for field in match.groups())
    now = time.monotonic()
    try:
        with open(FILE, encoding="ascii") as f:
            entries = json.load(f)
    except FileNotFoundError:
        entries = {}
    entries = {k: v for k, v in entries.items() if 0 < v[1] - now <= TTL}
    if action == "+":
        if session not in entries and len(entries) >= LIMIT:
            return 503, b""
        entries[session] = [player, int(now + TTL)]
    else:
        entries.pop(session, None)
    # A single process writes only to tmpfs. The response never includes session keys.
    with open(FILE + ".new", "w", encoding="ascii") as f:
        json.dump(entries, f, separators=(",", ":"))
    os.replace(FILE + ".new", FILE)
    return 200, b"" if action == "-" else b"".join(bytes.fromhex(v[0]) for v in entries.values())


class Handler(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def do_POST(self):
        if self.path != PATH or self.headers.get("Content-Length") != "65":
            self.send_error(400)
            return
        status, body = update(self.rfile.read(65))
        self.send_response(status)
        self.send_header("Content-Type", "application/octet-stream")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)


if __name__ == "__main__":
    with socket.socket(fileno=3) as listener:
        listener.settimeout(1.0)
        while True:
            try:
                connection, _ = listener.accept()
            except TimeoutError:
                break
            with connection:
                connection.settimeout(1.0)
                try:
                    Handler(connection, ("localhost", 0), None)
                except OSError:
                    pass
