// Walks the vault and splits its markdown notes into searchable chunks.
// Mirrors the chunking approach of the companion CLI tool in
// ../obsidian-search, reimplemented here with no dependency beyond the
// Obsidian API so it runs on both desktop and mobile.

import type { App } from "obsidian";

export interface Chunk {
  path: string;
  title: string;
  heading: string;
  text: string;
  tags: string[];
}

const FRONTMATTER_RE = /^---\s*\n([\s\S]*?\n)---\s*\n?/;
const TAG_LINE_RE = /^tags:\s*(.*)$/m;
const INLINE_TAG_RE = /(?<!\S)#([A-Za-z0-9_/-]+)/g;
const HEADING_RE = /^(#{1,6})\s+(.*)$/gm;
const MAX_CHUNK_CHARS = 1500;

function extractFrontmatterTags(frontmatter: string): string[] {
  const match = TAG_LINE_RE.exec(frontmatter);
  if (!match) return [];
  let raw = match[1].trim();
  if (raw.startsWith("[")) {
    raw = raw.replace(/^\[|\]$/g, "");
    return raw
      .split(",")
      .map((t) => t.trim().replace(/^['"]|['"]$/g, ""))
      .filter(Boolean);
  }
  return raw ? [raw] : [];
}

function splitIntoSections(body: string): Array<[string, string]> {
  const headings: Array<{ heading: string; start: number; end: number }> = [];
  const re = new RegExp(HEADING_RE.source, "gm");
  let match: RegExpExecArray | null;
  while ((match = re.exec(body)) !== null) {
    headings.push({ heading: match[2].trim(), start: match.index, end: match.index + match[0].length });
  }
  if (headings.length === 0) return [["", body]];

  const sections: Array<[string, string]> = [];
  if (headings[0].start > 0) sections.push(["", body.slice(0, headings[0].start)]);
  for (let i = 0; i < headings.length; i++) {
    const start = headings[i].end;
    const end = i + 1 < headings.length ? headings[i + 1].start : body.length;
    sections.push([headings[i].heading, body.slice(start, end)]);
  }
  return sections;
}

function chunkNote(path: string, title: string, body: string, tags: string[]): Chunk[] {
  const chunks: Chunk[] = [];
  for (const [heading, sectionTextRaw] of splitIntoSections(body)) {
    const sectionText = sectionTextRaw.trim();
    if (!sectionText) continue;
    for (let i = 0; i < sectionText.length; i += MAX_CHUNK_CHARS) {
      const piece = sectionText.slice(i, i + MAX_CHUNK_CHARS).trim();
      if (piece) chunks.push({ path, title, heading, text: piece, tags });
    }
  }
  if (chunks.length === 0) {
    chunks.push({ path, title, heading: "", text: "(empty note)", tags });
  }
  return chunks;
}

/** Read every markdown note in the vault and split it into searchable chunks. */
export async function loadVault(app: App): Promise<Chunk[]> {
  const chunks: Chunk[] = [];
  for (const file of app.vault.getMarkdownFiles()) {
    const raw = await app.vault.cachedRead(file);

    let body = raw;
    const tags: string[] = [];
    const fmMatch = FRONTMATTER_RE.exec(raw);
    if (fmMatch) {
      tags.push(...extractFrontmatterTags(fmMatch[1]));
      body = raw.slice(fmMatch[0].length);
    }
    const inlineRe = new RegExp(INLINE_TAG_RE.source, "g");
    let inlineMatch: RegExpExecArray | null;
    while ((inlineMatch = inlineRe.exec(body)) !== null) {
      tags.push(inlineMatch[1]);
    }

    chunks.push(...chunkNote(file.path, file.basename, body, Array.from(new Set(tags))));
  }
  return chunks;
}
