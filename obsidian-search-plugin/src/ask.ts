// Synthesizes a natural-language answer from retrieved vault chunks via Claude.
//
// Uses Obsidian's requestUrl instead of fetch/the Anthropic SDK: requestUrl
// is Obsidian's CORS-exempt request API and is required for reliable
// network calls from a plugin on mobile (iOS/Android WebViews block a
// plain cross-origin fetch that the desktop app would allow).

import { requestUrl } from "obsidian";
import type { ScoredChunk } from "./search";

export const DEFAULT_MODEL = "claude-opus-5";
const ANTHROPIC_VERSION = "2023-06-01";

const SYSTEM_PROMPT = `You are a research assistant answering questions about the user's personal Obsidian notes vault. You are given note excerpts retrieved by keyword search - they may be incomplete or only partially relevant to the question.

Rules:
- Answer using only the provided excerpts. If they don't contain the answer, say so plainly instead of guessing or using outside knowledge.
- Cite every claim with the note title in brackets, e.g. [Meeting Notes 2026-01-04].
- If excerpts disagree or give conflicting information, point that out rather than silently picking one.
- Be concise - this is often read on a phone.`;

function formatContext(scoredChunks: ScoredChunk[]): string {
  return scoredChunks
    .map((sc, i) => {
      const heading = sc.chunk.heading ? ` > ${sc.chunk.heading}` : "";
      return `### Excerpt ${i + 1} - [${sc.chunk.title}]${heading} (${sc.chunk.path})\n${sc.chunk.text}`;
    })
    .join("\n\n");
}

/** Ask Claude to answer `question` using only the given note excerpts. */
export async function ask(
  apiKey: string,
  question: string,
  scoredChunks: ScoredChunk[],
  model: string = DEFAULT_MODEL,
  effort: string = "medium"
): Promise<string> {
  if (scoredChunks.length === 0) {
    return "No notes in your vault matched that query.";
  }
  if (!apiKey) {
    throw new Error("No Anthropic API key set. Add one in this plugin's settings.");
  }

  const context = formatContext(scoredChunks);
  const body = {
    model,
    max_tokens: 4096,
    system: [{ type: "text", text: SYSTEM_PROMPT, cache_control: { type: "ephemeral" } }],
    thinking: { type: "adaptive" },
    output_config: { effort },
    messages: [
      {
        role: "user",
        content: `Notes excerpts:\n\n${context}\n\n---\n\nQuestion: ${question}`,
      },
    ],
  };

  const response = await requestUrl({
    url: "https://api.anthropic.com/v1/messages",
    method: "POST",
    headers: {
      "content-type": "application/json",
      "x-api-key": apiKey,
      "anthropic-version": ANTHROPIC_VERSION,
    },
    body: JSON.stringify(body),
    throw: false,
  });

  if (response.status >= 400) {
    const message = response.json?.error?.message ?? response.text ?? `HTTP ${response.status}`;
    throw new Error(`Claude API error: ${message}`);
  }

  const data = response.json;
  if (data.stop_reason === "refusal") {
    return "Claude declined to answer that question.";
  }

  const textBlocks = (data.content ?? [])
    .filter((block: { type: string }) => block.type === "text")
    .map((block: { text: string }) => block.text);
  return textBlocks.join("").trim();
}
