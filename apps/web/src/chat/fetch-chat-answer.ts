import { parseJson } from "#/lib/parse-json.ts";
import { postJson } from "#/lib/post-json.ts";
import { readEvents } from "#/lib/read-events.ts";
import type { ChatEvents, ChatRequest, ChatResult } from "./chat-answer.ts";

/** An answer as far as it has arrived. The result is null until the answer is complete. */
export type ChatAnswer = { text: string; result: ChatResult | null };

/**
 * Asks the chat and calls `onText` with the whole text so far whenever a piece arrives.
 * Returns the complete answer. Throws when the answer is cut off.
 */
export async function fetchChatAnswer(
  request: ChatRequest,
  signal: AbortSignal,
  onText: (text: string) => void,
): Promise<ChatAnswer> {
  const response = await postJson("/api/chat", request, signal);

  if (!response.ok || !response.body) throw new Error(`Asking the chat failed: ${response.status}`);

  let text = "";
  for await (const { name, data } of readEvents(response.body)) {
    // A piece that was already read must not overwrite the answer of a newer request.
    signal.throwIfAborted();

    if (name === "end") return { text, result: parseJson(data) as ChatEvents["end"] };
    if (name === "text") {
      text += (parseJson(data) as ChatEvents["text"]).text;
      onText(text);
    }
  }

  throw new Error("The chat's answer was cut off");
}
