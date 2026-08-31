"""Local web UI for asking questions about your vault - reachable from your phone.

Run this on the machine that holds your vault (or a synced copy of it), then
open it from your phone's browser over your private Tailscale network - the
same "no cloud relay" pattern this repo's BradGuard apps use. There is no
TLS and auth is a single shared token, so only ever bind/expose this on a
private network (Tailscale, LAN you trust) - never on the open internet.

    obsidian-search-server --vault ~/ObsidianVault
"""

from __future__ import annotations

import argparse
import json
import secrets
import sys
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

import anthropic

from .ask import DEFAULT_MODEL, ask
from .indexer import load_vault
from .search import search

REINDEX_INTERVAL_SECONDS = 60

PAGE = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Vault Search</title>
<style>
  :root { color-scheme: light dark; }
  body { font-family: -apple-system, system-ui, sans-serif; max-width: 640px; margin: 0 auto; padding: 1rem; }
  textarea { width: 100%; box-sizing: border-box; font: inherit; padding: 0.6rem; border-radius: 8px; border: 1px solid #8884; min-height: 4.5rem; }
  button { font: inherit; padding: 0.6rem 1.2rem; border-radius: 8px; border: none; background: #4a5fd6; color: white; margin-top: 0.6rem; }
  button:disabled { opacity: 0.5; }
  #answer { white-space: pre-wrap; margin-top: 1.2rem; line-height: 1.45; }
  #sources { margin-top: 0.8rem; font-size: 0.85rem; opacity: 0.75; }
  #status { font-size: 0.85rem; opacity: 0.6; margin-top: 0.4rem; }
</style>
</head>
<body>
  <h2>Vault Search</h2>
  <textarea id="q" placeholder="Ask something about your notes..."></textarea><br>
  <button id="go">Ask</button>
  <div id="status"></div>
  <div id="answer"></div>
  <div id="sources"></div>
<script>
const token = new URLSearchParams(location.search).get("token") || localStorage.getItem("vault_token") || "";
if (token) localStorage.setItem("vault_token", token);

document.getElementById("go").addEventListener("click", async () => {
  const q = document.getElementById("q").value.trim();
  if (!q) return;
  const btn = document.getElementById("go");
  const status = document.getElementById("status");
  const answer = document.getElementById("answer");
  const sources = document.getElementById("sources");
  btn.disabled = true;
  status.textContent = "Searching...";
  answer.textContent = "";
  sources.textContent = "";
  try {
    const res = await fetch("/api/ask", {
      method: "POST",
      headers: { "Content-Type": "application/json", "X-Vault-Token": token },
      body: JSON.stringify({ question: q }),
    });
    const data = await res.json();
    if (!res.ok) {
      status.textContent = "Error: " + (data.error || res.status);
      return;
    }
    status.textContent = "";
    answer.textContent = data.answer;
    sources.textContent = data.sources.length ? "Sources: " + data.sources.join(", ") : "";
  } catch (e) {
    status.textContent = "Error: " + e;
  } finally {
    btn.disabled = false;
  }
});
</script>
</body>
</html>"""


class VaultIndex:
    def __init__(self, vault_path: Path):
        self.vault_path = vault_path
        self.chunks = []
        self.last_indexed = 0.0
        self.reindex()

    def reindex(self) -> None:
        self.chunks = load_vault(self.vault_path)
        self.last_indexed = time.monotonic()

    def maybe_reindex(self) -> None:
        if time.monotonic() - self.last_indexed > REINDEX_INTERVAL_SECONDS:
            self.reindex()


def make_handler(index: VaultIndex, client: anthropic.Anthropic, token: str, model: str, effort: str):
    class Handler(BaseHTTPRequestHandler):
        def _check_token(self) -> bool:
            if not token:
                return True
            supplied = self.headers.get("X-Vault-Token", "")
            if not supplied:
                supplied = parse_qs(urlparse(self.path).query).get("token", [""])[0]
            return secrets.compare_digest(supplied, token)

        def _send_json(self, status: int, payload: dict) -> None:
            body = json.dumps(payload).encode("utf-8")
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def do_GET(self):
            if urlparse(self.path).path != "/":
                self.send_response(404)
                self.end_headers()
                return
            if not self._check_token():
                self.send_response(401)
                self.end_headers()
                self.wfile.write(b"missing/invalid token")
                return
            body = PAGE.encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def do_POST(self):
            if urlparse(self.path).path != "/api/ask":
                self.send_response(404)
                self.end_headers()
                return
            if not self._check_token():
                self._send_json(401, {"error": "missing or invalid token"})
                return

            length = int(self.headers.get("Content-Length", 0))
            try:
                payload = json.loads(self.rfile.read(length) or b"{}")
                question = str(payload["question"]).strip()
            except (KeyError, ValueError, json.JSONDecodeError):
                self._send_json(400, {"error": 'expected JSON body: {"question": "..."}'})
                return
            if not question:
                self._send_json(400, {"error": "question is empty"})
                return

            index.maybe_reindex()
            scored = search(index.chunks, question, top_k=8)
            try:
                answer = ask(client, question, scored, model=model, effort=effort)
            except TypeError:
                # The SDK raises a bare TypeError (not AuthenticationError) when no
                # credential source is configured at all.
                self._send_json(502, {"error": "no valid Anthropic API credentials found on the server"})
                return
            except anthropic.APIError as e:
                self._send_json(502, {"error": f"Claude API error: {e}"})
                return

            sources = sorted({str(sc.chunk.path) for sc in scored})
            self._send_json(200, {"answer": answer, "sources": sources})

        def log_message(self, fmt, *log_args):
            sys.stderr.write(f"{self.address_string()} - {fmt % log_args}\n")

    return Handler


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        prog="obsidian-search-server",
        description="Run a local web UI for asking questions about your Obsidian vault - reach it from your phone over Tailscale.",
    )
    parser.add_argument("--vault", required=True, type=Path, help="Path to the Obsidian vault folder")
    parser.add_argument(
        "--host",
        default="0.0.0.0",
        help="Bind address (default: 0.0.0.0 - all interfaces, including your Tailscale interface)",
    )
    parser.add_argument("--port", type=int, default=8799, help="Bind port (default: 8799)")
    parser.add_argument(
        "--token",
        default=None,
        help="Shared token required to use the server (default: auto-generated and printed on startup)",
    )
    parser.add_argument("--model", default=DEFAULT_MODEL)
    parser.add_argument("--effort", default="medium", choices=["low", "medium", "high", "xhigh", "max"])
    args = parser.parse_args(argv)

    if not args.vault.is_dir():
        print(f"error: vault path does not exist or is not a directory: {args.vault}", file=sys.stderr)
        return 1

    token = args.token or secrets.token_urlsafe(16)
    index = VaultIndex(args.vault)
    print(f"Indexed {len(index.chunks)} note excerpts from {args.vault}")

    client = anthropic.Anthropic()
    handler = make_handler(index, client, token, args.model, args.effort)
    httpd = ThreadingHTTPServer((args.host, args.port), handler)

    print(f"Serving on http://{args.host}:{args.port}")
    print(f"From your phone (via Tailscale): http://<this-machine's-tailscale-ip-or-magicdns>:{args.port}/?token={token}")
    print("Keep that token private - anyone with it and tailnet access can query your vault.")

    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        pass
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
