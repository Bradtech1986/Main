// Dependency-free keyword ranking over indexed vault chunks.
//
// This is a deliberately simple term-overlap scorer (not real BM25 or
// embeddings) so retrieval works fully offline before Claude is ever
// called. Title/heading/tag matches are weighted higher than body matches.

import type { Chunk } from "./indexer";

const WORD_RE = /[A-Za-z0-9']+/g;

const TITLE_WEIGHT = 5;
const HEADING_WEIGHT = 3;
const TAG_WEIGHT = 2;

export interface ScoredChunk {
  chunk: Chunk;
  score: number;
}

function tokenize(text: string): string[] {
  return (text.match(WORD_RE) ?? []).map((w) => w.toLowerCase());
}

function countMap(tokens: string[]): Map<string, number> {
  const m = new Map<string, number>();
  for (const t of tokens) m.set(t, (m.get(t) ?? 0) + 1);
  return m;
}

/**
 * Rank chunks by term overlap with the query and return the top matches.
 * At most `maxPerNote` chunks are kept per source note so results aren't
 * dominated by one very long file.
 */
export function search(chunks: Chunk[], query: string, topK = 8, maxPerNote = 2): ScoredChunk[] {
  const queryTerms = tokenize(query);
  if (queryTerms.length === 0) return [];
  const querySet = new Set(queryTerms);

  const scored: ScoredChunk[] = [];
  for (const chunk of chunks) {
    const titleTerms = new Set(tokenize(chunk.title));
    const headingTerms = new Set(tokenize(chunk.heading));
    const tagTerms = new Set(chunk.tags.map((t) => t.toLowerCase()));
    const bodyCounts = countMap(tokenize(chunk.text));

    let score = 0;
    for (const t of querySet) {
      if (titleTerms.has(t)) score += TITLE_WEIGHT;
      if (headingTerms.has(t)) score += HEADING_WEIGHT;
      if (tagTerms.has(t)) score += TAG_WEIGHT;
    }
    for (const t of queryTerms) score += bodyCounts.get(t) ?? 0;

    if (score > 0) scored.push({ chunk, score });
  }

  scored.sort((a, b) => b.score - a.score);

  const picked: ScoredChunk[] = [];
  const perNoteCount = new Map<string, number>();
  for (const sc of scored) {
    const key = sc.chunk.path;
    const count = perNoteCount.get(key) ?? 0;
    if (count >= maxPerNote) continue;
    picked.push(sc);
    perNoteCount.set(key, count + 1);
    if (picked.length >= topK) break;
  }
  return picked;
}
