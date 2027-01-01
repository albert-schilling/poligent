import { expect, test } from "vitest";
import { type ServerEvent, readEvents } from "./read-events.ts";

async function readAll(chunks: Uint8Array<ArrayBuffer>[]): Promise<ServerEvent[]> {
  const body = new ReadableStream<Uint8Array<ArrayBuffer>>({
    start(controller) {
      for (const chunk of chunks) controller.enqueue(chunk);
      controller.close();
    },
  });

  return Array.fromAsync(readEvents(body));
}

/** Splits the text into single bytes, the worst way a network can cut it. */
function toBytes(text: string) {
  return Array.from(new TextEncoder().encode(text), (byte) => Uint8Array.of(byte));
}

test.each([
  [
    "Spring's format",
    'event:text\ndata:{"text":"für"}\n\n',
    { name: "text", data: '{"text":"für"}' },
  ],
  ["a space after the colon", "event: end\ndata: {}\n\n", { name: "end", data: "{}" }],
  ["Windows line ends", "event: end\r\ndata: {}\r\n\r\n", { name: "end", data: "{}" }],
  [
    "Unicode line separators in the text",
    "data: a\u2028data: b\u2029c\n\n",
    { name: "message", data: "a\u2028data: b\u2029c" },
  ],
  ["several data lines", "data: a\ndata: b: c\n\n", { name: "message", data: "a\nb: c" }],
])("reads an event with %s, whatever way it is cut", async (_, text, event) => {
  expect(await readAll(toBytes(text))).toEqual([event]);
  expect(await readAll([new TextEncoder().encode(text + text)])).toEqual([event, event]);
});

test("skips comments and an event that is cut off", async () => {
  const text = ": keep open\n\ndata: whole\n\ndata: cut of";

  expect(await readAll(toBytes(text))).toEqual([{ name: "message", data: "whole" }]);
});
