#!/usr/bin/env python3
"""
Local reverse proxy between the scanners and the test system (listens on 127.0.0.1 only):
 - adds a fresh access token to every request, so a scan can run longer than the token lifetime
 - limits the request rate
 - blocks requests with side effects. Unless --allow-writes is set only reads and searches pass.
   Writing backoffice calls (settings, index rebuild, mail retry, ...) never pass.
"""
import argparse
import http.client
import re
import ssl
import threading
import time
import urllib.parse
from collections import Counter
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

from scanlib import TIMEOUT, check_target, env, session

READ_METHODS = {"GET", "HEAD", "OPTIONS"}
READ_POSTS = re.compile(r"^/api/(backoffice/(account|audience|category|event)/search|portal/event/search|portal/finder/preview|external/event/search)/?$")
HOP_HEADERS = {"connection", "keep-alive", "transfer-encoding", "te", "trailer", "upgrade", "proxy-connection", "host", "authorization", "content-length"}


def allowed(method, raw_path, allow_writes):
    path = urllib.parse.unquote(urllib.parse.urlsplit(raw_path).path)
    if method in READ_METHODS:
        return True
    if method == "POST" and READ_POSTS.match(path):
        return True
    # only a plain, normalized path outside the backoffice - no tricks like /api/portal/../backoffice
    return allow_writes and path.startswith(("/api/portal/", "/api/external/")) and ".." not in path and "//" not in path


class Limiter:
    def __init__(self, rate):
        self.interval, self.next, self.lock = 1 / rate, 0.0, threading.Lock()

    def wait(self):
        with self.lock:
            now = time.monotonic()
            slot = max(now, self.next)
            self.next = slot + self.interval
        time.sleep(slot - now)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--role", choices=["member", "admin"], required=True)
    parser.add_argument("--port", type=int, required=True)
    parser.add_argument("--allow-writes", action="store_true")
    args = parser.parse_args()

    target = urllib.parse.urlsplit(check_target(env("ADMIN_URL" if args.role == "admin" else "PORTAL_URL")))
    login, limiter, stats = session(args.role), Limiter(float(env("SECURITY_RATE", "15"))), Counter()

    class Handler(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def handle_any(self):
            body = self.read_body()
            path = re.sub(r"^https?://[^/]+", "", self.path) or "/"
            if not allowed(self.command, path, args.allow_writes):
                stats["blocked"] += 1
                return self.reply(403, [("X-Scan-Guard", "blocked")], b"blocked by scan guard")
            limiter.wait()
            headers = {k: v for k, v in self.headers.items() if k.lower() not in HOP_HEADERS}
            # the backend rejects raw characters like { " < with 401 before any of its code runs, so the payload has to be encoded
            path = urllib.parse.quote(path, safe="/?&=%:;,+~!*'()@$")
            try:
                headers["Authorization"] = f"Bearer {login.token()}"
                connection = http.client.HTTPSConnection if target.scheme == "https" else http.client.HTTPConnection
                options = {"context": ssl.create_default_context()} if target.scheme == "https" else {}
                upstream = connection(target.hostname, target.port, timeout=TIMEOUT, **options)
                upstream.request(self.command, path, body=body, headers=headers)
                response = upstream.getresponse()
                data = response.read()
                upstream.close()
            except (OSError, http.client.HTTPException, RuntimeError) as e:
                stats["error"] += 1
                return self.reply(502, [], type(e).__name__.encode())
            stats[response.status] += 1
            self.reply(response.status, [(k, v) for k, v in response.getheaders() if k.lower() not in HOP_HEADERS], data)

        def read_body(self):
            if "chunked" not in self.headers.get("Transfer-Encoding", "").lower():
                length = int(self.headers.get("Content-Length") or 0)
                return self.rfile.read(length) if length else None
            data = b""
            while size := int(self.rfile.readline().split(b";")[0], 16):
                data += self.rfile.read(size)
                self.rfile.readline()
            while self.rfile.readline().strip():  # trailer
                pass
            return data

        def reply(self, status, headers, data):
            self.send_response_only(status)
            for k, v in headers:
                self.send_header(k, v)
            self.send_header("Content-Length", str(len(data)))
            try:
                self.end_headers()
                if self.command != "HEAD":
                    self.wfile.write(data)
            except (BrokenPipeError, ConnectionResetError):  # the scanner did not wait for the answer
                self.close_connection = True

        do_GET = do_HEAD = do_OPTIONS = do_POST = do_PUT = do_DELETE = do_PATCH = do_TRACE = handle_any

        def log_message(self, *_):
            pass

    server = ThreadingHTTPServer(("127.0.0.1", args.port), Handler)

    def report():
        while True:
            time.sleep(60)
            print(time.strftime("%H:%M:%S"), dict(stats), flush=True)

    threading.Thread(target=report, daemon=True).start()
    print(f"ready: {args.role} -> {target.geturl()} (writes: {args.allow_writes})", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
