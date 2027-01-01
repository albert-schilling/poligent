/** Sends a `POST` with a JSON body. Personal data belongs in the body, never in the path. */
export function postJson(path: string, body: unknown, signal: AbortSignal): Promise<Response> {
  return fetch(path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
    signal,
  });
}
