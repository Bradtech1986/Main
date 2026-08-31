# Vault Search (Ask Claude) - Obsidian plugin

An Obsidian plugin that runs entirely on your device (desktop **and**
mobile) and lets you ask natural-language questions about your vault. It
searches your notes locally, sends only the relevant excerpts to Claude,
and shows you an answer with citations back to the notes it used.

No laptop, server, or Tailscale needed to search from your phone - once
this plugin is in your vault's `.obsidian/plugins` folder (which syncs
along with the rest of your vault, the same way your notes already do),
it works right inside the Obsidian app on that device.

## Install (this isn't on the Community Plugins store, so it's a manual copy)

1. Copy three files from this folder into
   `<YourVault>/.obsidian/plugins/vault-search-ai/` (create the folder if
   it doesn't exist):
   - `manifest.json`
   - `main.js`
   - `styles.css`
2. In Obsidian: **Settings → Community plugins**. If community plugins are
   off, turn them on (there's a one-time safety toggle Obsidian shows the
   first time). Find **Vault Search (Ask Claude)** in the list and enable
   it.
3. Open the plugin's settings (still under Community plugins) and paste in
   your Anthropic API key.
4. Ask a question: click the search icon in the left ribbon, or run the
   command **Ask your vault a question** (`Cmd/Ctrl+P`, then search for
   it).

### Getting it onto your phone

Since your vault already syncs between your laptop and phone (Obsidian
Sync, iCloud, etc.), the easiest path is:

1. Do the install steps above once, on your laptop.
2. Let your normal sync carry the new `.obsidian/plugins/vault-search-ai/`
   folder to your phone (this can take a minute, same as any other vault
   change).
3. On your phone, open Obsidian → **Settings → Community plugins**, enable
   it there too (plugin enablement is per-device), and add your API key in
   its settings (settings are stored per-device, not synced, so you'll
   enter the key once on each device).

If your sync setup doesn't carry the `.obsidian` folder, copy the three
files directly onto the phone with a file manager instead.

## Usage

Ask things like *"what did I decide about the roof repair?"* or
*"summarize my notes tagged #project-x"*. The plugin:

1. Scans every markdown note in your vault locally (split by heading) and
   ranks sections by keyword relevance to your question - this step never
   leaves your device.
2. Sends only the top-matching excerpts (default: 8, adjustable in
   settings) to the Claude API.
3. Shows Claude's answer plus which notes it cited.

## Settings

- **Anthropic API key** - required; stored locally in this vault's plugin
  data on this device.
- **Model** - Claude model ID (defaults to `claude-opus-5`).
- **Thinking effort** - `low` through `max`; higher can improve answers on
  hard questions at higher cost.
- **Notes per answer** - how many excerpts to send as context (3-20).

## Privacy

Only the note excerpts judged relevant to your specific question are ever
sent to the Claude API - not your whole vault. The prompt instructs Claude
to answer only from those excerpts and say so when they don't contain an
answer, rather than guessing.

## Development

```bash
npm install
npm run build   # type-checks with tsc, then bundles src/main.ts -> main.js
```

`npm run dev` runs an esbuild watcher instead of a one-shot build, for
iterating with hot-reload plugins like *Hot-Reload*.

## Limitations

- Retrieval is simple keyword/term-overlap matching, not semantic search -
  it won't find conceptually related notes that don't share vocabulary
  with your question.
- Re-scans the whole vault on every question (fine up to several thousand
  notes on modern phones; may feel slow on very large vaults).
