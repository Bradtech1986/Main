"""Command-line entry point: ask a one-off question about your vault.

    obsidian-search --vault ~/ObsidianVault "what did I decide about the roof?"
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

import anthropic

from .ask import DEFAULT_MODEL, ask
from .indexer import load_vault
from .search import search


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        prog="obsidian-search",
        description="Search an Obsidian vault and answer a question about its notes using Claude.",
    )
    parser.add_argument("question", help="The question to ask about your vault")
    parser.add_argument("--vault", required=True, type=Path, help="Path to the Obsidian vault folder")
    parser.add_argument("--top-k", type=int, default=8, help="Number of note excerpts to feed to Claude (default: 8)")
    parser.add_argument("--model", default=DEFAULT_MODEL, help=f"Claude model ID (default: {DEFAULT_MODEL})")
    parser.add_argument(
        "--effort",
        default="medium",
        choices=["low", "medium", "high", "xhigh", "max"],
        help="Thinking effort (default: medium)",
    )
    parser.add_argument("--show-sources", action="store_true", help="Print which notes were used as context, to stderr")
    args = parser.parse_args(argv)

    if not args.vault.is_dir():
        print(f"error: vault path does not exist or is not a directory: {args.vault}", file=sys.stderr)
        return 1

    chunks = load_vault(args.vault)
    if not chunks:
        print(f"error: no markdown notes found under {args.vault}", file=sys.stderr)
        return 1

    scored = search(chunks, args.question, top_k=args.top_k)

    if args.show_sources:
        for sc in scored:
            where = f" > {sc.chunk.heading}" if sc.chunk.heading else ""
            print(f"  [{sc.score:.1f}] {sc.chunk.path}{where}", file=sys.stderr)

    try:
        client = anthropic.Anthropic()
        answer = ask(client, args.question, scored, model=args.model, effort=args.effort)
    except (anthropic.AuthenticationError, TypeError):
        # The SDK raises a bare TypeError (not AuthenticationError) when no
        # credential source is configured at all.
        print(
            "error: no valid Anthropic API credentials found.\n"
            "Set ANTHROPIC_API_KEY, or run `ant auth login`.",
            file=sys.stderr,
        )
        return 1
    except anthropic.APIError as e:
        print(f"error: Claude API request failed: {e}", file=sys.stderr)
        return 1

    print(answer)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
