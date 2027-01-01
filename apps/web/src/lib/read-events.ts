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
  const fields = block.split(/\r?\n/).map((line) => {
    const [, name = "", value = ""] = /^([^:]*):? ?(.*)$/.exec(line) ?? [];

    return { name, value };
  });
  const data = fields.filter(({ name }) => name === "data").map(({ value }) => value);
  if (data.length === 0) return null;

  return {
    name: fields.findLast(({ name }) => name === "event")?.value ?? "message",
    data: data.join("\n"),
  };
}
