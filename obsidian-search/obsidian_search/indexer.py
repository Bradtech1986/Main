"""Walks an Obsidian vault and splits its markdown notes into searchable chunks."""

from __future__ import annotations

import re
from dataclasses import dataclass, field
from pathlib import Path

FRONTMATTER_RE = re.compile(r"\A---\s*\n(.*?\n)---\s*\n?", re.DOTALL)
TAG_LINE_RE = re.compile(r"^tags:\s*(.*)$", re.MULTILINE)
INLINE_TAG_RE = re.compile(r"(?<!\S)#([A-Za-z0-9_/-]+)")
HEADING_RE = re.compile(r"^(#{1,6})\s+(.*)$", re.MULTILINE)

DEFAULT_EXCLUDE_DIRS = (".obsidian", ".trash", ".git")
MAX_CHUNK_CHARS = 1500


@dataclass
class Chunk:
    path: Path
    title: str
    heading: str
    text: str
    tags: tuple[str, ...] = field(default_factory=tuple)


def _extract_frontmatter_tags(frontmatter: str) -> list[str]:
    match = TAG_LINE_RE.search(frontmatter)
    if not match:
        return []
    raw = match.group(1).strip()
    if raw.startswith("["):
        raw = raw.strip("[]")
        return [t.strip().strip("'\"") for t in raw.split(",") if t.strip()]
    return [raw] if raw else []


def _split_into_sections(body: str) -> list[tuple[str, str]]:
    headings = list(HEADING_RE.finditer(body))
    if not headings:
        return [("", body)]

    sections: list[tuple[str, str]] = []
    first_start = headings[0].start()
    if first_start > 0:
        sections.append(("", body[:first_start]))
    for i, h in enumerate(headings):
        heading_text = h.group(2).strip()
        start = h.end()
        end = headings[i + 1].start() if i + 1 < len(headings) else len(body)
        sections.append((heading_text, body[start:end]))
    return sections


def _chunk_note(path: Path, title: str, body: str, tags: list[str]) -> list[Chunk]:
    chunks: list[Chunk] = []
    for heading, section_text in _split_into_sections(body):
        section_text = section_text.strip()
        if not section_text:
            continue
        for i in range(0, len(section_text), MAX_CHUNK_CHARS):
            piece = section_text[i : i + MAX_CHUNK_CHARS].strip()
            if piece:
                chunks.append(Chunk(path=path, title=title, heading=heading, text=piece, tags=tuple(tags)))

    if not chunks:
        chunks.append(Chunk(path=path, title=title, heading="", text="(empty note)", tags=tuple(tags)))
    return chunks


def load_vault(vault_path: Path, exclude_dirs: tuple[str, ...] = DEFAULT_EXCLUDE_DIRS) -> list[Chunk]:
    """Walk the vault and return searchable chunks for every markdown note.

    Each note is split on its own headings so a query can match (and cite) a
    specific section of a long note rather than the whole file.
    """
    chunks: list[Chunk] = []
    for md_path in sorted(vault_path.rglob("*.md")):
        rel_path = md_path.relative_to(vault_path)
        if any(part in exclude_dirs for part in rel_path.parts):
            continue
        try:
            raw = md_path.read_text(encoding="utf-8")
        except (UnicodeDecodeError, OSError):
            continue

        body = raw
        tags: list[str] = []
        fm_match = FRONTMATTER_RE.match(raw)
        if fm_match:
            tags.extend(_extract_frontmatter_tags(fm_match.group(1)))
            body = raw[fm_match.end() :]
        tags.extend(INLINE_TAG_RE.findall(body))

        chunks.extend(_chunk_note(rel_path, md_path.stem, body, sorted(set(tags))))
    return chunks
