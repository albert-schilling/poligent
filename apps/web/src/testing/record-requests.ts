import { http } from "msw";
import { worker } from "./msw-worker.ts";

/** Records the URL and body of every `POST` until the test ends. The usual handlers still answer. */
export function recordRequests(): { url: string; body: unknown }[] {
  const requests: { url: string; body: unknown }[] = [];

  worker.use(
    http.post("*", async ({ request }) => {
      // Without a response, MSW goes on to the next handler.
      requests.push({ url: request.url, body: await request.clone().json() });
    }),
  );

  return requests;
}
