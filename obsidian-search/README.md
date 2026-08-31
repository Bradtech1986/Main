# Obsidian Vault Search

Ask natural-language questions about your Obsidian vault and get an answer
synthesized by Claude, with citations back to the specific notes it used.

It works in two steps:

1. **Retrieval** - a small, dependency-free keyword search scans every
   markdown note in your vault (split by heading) and ranks the sections
   most relevant to your question. This runs entirely locally - no note
   content leaves your machine at this step.
2. **Answering** - only the top-matching excerpts (not your whole vault) are
   sent to Claude, which answers your question and cites which note(s) it
   used.

## Install

```bash
cd obsidian-search
pip install -r requirements.txt
```

You'll need an Anthropic API key. Set it once:

```bash
export ANTHROPIC_API_KEY=sk-ant-...
```

(Or run `ant auth login` if you have the Anthropic CLI - either credential
source works, see the Anthropic SDK docs for details.)

## Usage: command line

```bash
python -m obsidian_search.cli --vault ~/ObsidianVault "what did I decide about the roof repair?"
```

Useful flags:

- `--top-k N` - how many note excerpts to feed Claude (default 8)
- `--effort low|medium|high|xhigh|max` - thinking effort (default `medium`)
- `--show-sources` - print which notes/sections were used, to stderr

If you installed the package (`pip install -e .`), the same thing works as
just `obsidian-search --vault ~/ObsidianVault "..."`.

## Usage: search from your phone

A CLI works great on your laptop, but not from a phone. The recommended
setup, since your vault already lives on both your phone and laptop:

**Run the web server on your laptop** (wherever the vault syncs to), and
**open it from your phone's browser over Tailscale** - the same private,
no-cloud-relay pattern this repo's BradGuard apps already use.

1. On your laptop, start the server, pointed at your local vault folder:

   ```bash
   python -m obsidian_search.server --vault ~/ObsidianVault
   ```

   It prints an auto-generated access token and a URL, e.g.:

   ```
   Indexed 812 note excerpts from /Users/you/ObsidianVault
   Serving on http://0.0.0.0:8799
   From your phone (via Tailscale): http://<this-machine's-tailscale-ip-or-magicdns>:8799/?token=AbCd1234...
   ```

2. Make sure Tailscale is running on both your laptop and your phone, on the
   same tailnet.

3. On your phone, open that URL (swap in your laptop's actual Tailscale IP
   or MagicDNS name, e.g. `my-laptop.tailXXXX.ts.net`, shown in the
   Tailscale app). You'll get a small mobile-friendly search box. The token
   is remembered in the browser after the first load, and you can
   "Add to Home Screen" for one-tap access.

The server re-indexes your vault automatically at most once a minute, so
edits made on your laptop show up shortly after you save them. Notes edited
only on your phone won't be picked up until they sync back to the laptop's
copy of the vault (Obsidian Sync / iCloud / git / whatever you use).

**Security note:** this server has no TLS and its only auth is the shared
token in the URL - it's designed to be reached only over your private
Tailscale network, never exposed on the open internet. Keep the token
private; anyone with it and tailnet access can query your notes.

### If you'd rather not run anything on your laptop

If your laptop isn't reliably on, you can instead run
`obsidian_search.server` directly on Android via
[Termux](https://termux.dev/) pointed at wherever your Obsidian app stores
its vault files locally, and reach it from the phone's own browser at
`http://localhost:8799`. This needs Termux, Python, and pip installed on
the phone - more setup than the laptop+Tailscale path above, but keeps
everything on-device.

## Privacy

Only the note excerpts the keyword search judges relevant to your specific
question (capped at `--top-k`, 8 by default) are ever sent to the Claude
API - not your whole vault. The system prompt instructs Claude to answer
only from those excerpts and say so when they don't contain an answer,
rather than guessing.

## Limitations

- The retrieval step is simple keyword/term-overlap matching, not semantic
  search or embeddings - it won't find conceptually related notes that don't
  share vocabulary with your question. Rephrasing the question with terms
  closer to the note's own wording usually helps.
- No persistent index/cache - the CLI re-scans the vault on every run
  (fine up to several thousand notes); the server caches in memory and
  refreshes at most once a minute.
