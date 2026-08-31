"""Dependency-free keyword ranking over indexed vault chunks.

This is a deliberately simple term-overlap scorer (not real BM25/embeddings)
so the whole tool has zero dependencies beyond the `anthropic` SDK and works
offline for the retrieval step - only the final answer synthesis calls out
to Claude.
"""

from __future__ import annotations

import re
from dataclasses import dataclass
from pathlib import Path

from .indexer import Chunk

WORD_RE = re.compile(r"[A-Za-z0-9']+")

TITLE_WEIGHT = 5.0
HEADING_WEIGHT = 3.0
TAG_WEIGHT = 2.0


def _tokenize(text: str) -> list[str]:
    return [w.lower() for w in WORD_RE.findall(text)]


@dataclass
class ScoredChunk:
    chunk: Chunk
    score: float


def search(chunks: list[Chunk], query: str, top_k: int = 8, max_per_note: int = 2) -> list[ScoredChunk]:
    """Rank chunks by term overlap with the query and return the top matches.

    Title/heading/tag matches are weighted higher than body matches, and at
    most `max_per_note` chunks are kept per source note so results aren't
    dominated by one very long file.
    """
    query_terms = _tokenize(query)
    if not query_terms:
        return []
    query_set = set(query_terms)

    scored: list[ScoredChunk] = []
    for chunk in chunks:
        title_terms = set(_tokenize(chunk.title))
        heading_terms = set(_tokenize(chunk.heading))
        tag_terms = {t.lower() for t in chunk.tags}
        body_terms = _tokenize(chunk.text)

        score = 0.0
        score += TITLE_WEIGHT * len(query_set & title_terms)
        score += HEADING_WEIGHT * len(query_set & heading_terms)
        score += TAG_WEIGHT * len(query_set & tag_terms)
        score += sum(body_terms.count(t) for t in query_terms)

        if score > 0:
            scored.append(ScoredChunk(chunk=chunk, score=score))

    scored.sort(key=lambda s: s.score, reverse=True)

    picked: list[ScoredChunk] = []
    per_note_count: dict[Path, int] = {}
    for sc in scored:
        key = sc.chunk.path
        if per_note_count.get(key, 0) >= max_per_note:
            continue
        picked.append(sc)
        per_note_count[key] = per_note_count.get(key, 0) + 1
        if len(picked) >= top_k:
            break
    return picked
