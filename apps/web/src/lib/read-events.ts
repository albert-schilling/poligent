/** One server-sent event. */
export type ServerEvent = { name: string; data: string };

/**
 * Reads server-sent events from a `fetch` response, because `EventSource` can't send a `POST`.
 * An event that the stream cuts off is dropped. Comments, IDs and retry times are ignored.
 */
export async function* readEvents(body: ReadableStream<BufferSource>): AsyncGenerator<ServerEvent> {
  const reader = body.pipeThrough(new TextDecoderStream()).getReader();
  let unread = "";

  try {
    for (;;) {
      const { done, value } = await reader.read();
      if (done) return;

      // A blank line ends an event. The last block may still be incomplete.
      const blocks = (unread + value).split(/\r?\n\r?\n/);
      unread = blocks.pop() ?? "";

      for (const block of blocks) {
        const event = parseEvent(block);
        if (event) yield event;
      }
    }
  } finally {
    // Closes the connection when the caller stops early. Has no effect on a finished or failed stream.
    await reader.cancel().catch(() => undefined);
  }
}

/** Returns null for a block without data, such as a comment that keeps the connection open. */
function parseEvent(block: string): ServerEvent | null {
  // Not a regex with the `m` flag, whose lines also end at U+2028 and U+2029, which a text may hold.
  const lines = block.split(/\r?\n/);
  const data = readField(lines, "data");
  if (data.length === 0) return null;

  return { name: readField(lines, "event").at(-1) ?? "message", data: data.join("\n") };
}

/** Returns the value of each line with this field name, without the optional space after the colon. */
function readField(lines: string[], name: string): string[] {
  return lines
    .filter((line) => line.startsWith(`${name}:`))
    .map((line) => line.slice(name.length + 1).replace(/^ /, ""));
}
