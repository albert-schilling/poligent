/** `JSON.parse` whose error doesn't quote the text, because errors end up in logs. */
export function parseJson(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    throw new Error("The response holds no valid JSON");
  }
}
