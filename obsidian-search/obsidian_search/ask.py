"""Synthesizes a natural-language answer from retrieved vault chunks via Claude."""

from __future__ import annotations

import anthropic

from .search import ScoredChunk

DEFAULT_MODEL = "claude-opus-5"

SYSTEM_PROMPT = """You are a research assistant answering questions about the \
user's personal Obsidian notes vault. You are given note excerpts retrieved \
by keyword search - they may be incomplete or only partially relevant to the \
question.

Rules:
- Answer using only the provided excerpts. If they don't contain the answer, \
say so plainly instead of guessing or using outside knowledge.
- Cite every claim with the note title in brackets, e.g. [Meeting Notes 2026-01-04].
- If excerpts disagree or give conflicting information, point that out rather \
than silently picking one.
- Be concise - this is often read on a phone."""


def _format_context(scored_chunks: list[ScoredChunk]) -> str:
    parts = []
    for i, sc in enumerate(scored_chunks, start=1):
        heading = f" > {sc.chunk.heading}" if sc.chunk.heading else ""
        parts.append(f"### Excerpt {i} - [{sc.chunk.title}]{heading} ({sc.chunk.path})\n{sc.chunk.text}")
    return "\n\n".join(parts)


def ask(
    client: anthropic.Anthropic,
    question: str,
    scored_chunks: list[ScoredChunk],
    model: str = DEFAULT_MODEL,
    effort: str = "medium",
) -> str:
    """Ask Claude to answer `question` using only the given note excerpts."""
    if not scored_chunks:
        return "No notes in the vault matched that query."

    context = _format_context(scored_chunks)
    response = client.messages.create(
        model=model,
        max_tokens=4096,
        system=[{"type": "text", "text": SYSTEM_PROMPT, "cache_control": {"type": "ephemeral"}}],
        thinking={"type": "adaptive"},
        output_config={"effort": effort},
        messages=[
            {
                "role": "user",
                "content": f"Notes excerpts:\n\n{context}\n\n---\n\nQuestion: {question}",
            }
        ],
    )

    if response.stop_reason == "refusal":
        return "Claude declined to answer that question."

    return "".join(block.text for block in response.content if block.type == "text").strip()
