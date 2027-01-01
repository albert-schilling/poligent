import { onlineManager } from "@tanstack/react-query";
import { HttpResponse, http } from "msw";
import { setupWorker } from "msw/browser";
import { healthHandlers } from "#/health/health-handlers.ts";
import {
  type ChatEvent,
  createSimulationHandlers,
  streamChatEvents,
} from "#/simulation/simulation-handlers.ts";

/** Answers network calls in tests and stories at once, with the simulation and every default handler. */
export const worker = setupWorker(...healthHandlers, ...createSimulationHandlers(noDelay));

/** Resolves at the next reset. MSW can't stop while a handler waits forever, so none does. */
let nextReset = Promise.withResolvers<void>();

/**
 * What the simulation can do instead of answering:
 * `LOADING` never answers, `ERROR` answers with 503, `EMPTY` has no Procedures, `OFFLINE` has no network.
 * `ANSWERING` stays in the middle of a chat answer, and `CUT_OFF` ends there.
 */
export type Scenario = "LOADING" | "ERROR" | "EMPTY" | "OFFLINE" | "ANSWERING" | "CUT_OFF";

/** Switches the simulation until the end of the test or story, which resets it. */
export function simulate(scenario: Scenario): void {
  switch (scenario) {
    case "LOADING":
      return worker.use(
        http.post("/api/*", async () => {
          await nextReset.promise;

          return HttpResponse.error();
        }),
      );
    case "ERROR":
      return worker.use(http.post("/api/*", () => new HttpResponse(null, { status: 503 })));
    case "EMPTY":
      return worker.use(...createSimulationHandlers(noDelay, []));
    case "OFFLINE":
      // TanStack Query then pauses a query instead of failing: `fetchStatus` is "paused".
      return onlineManager.setOnline(false);
    case "ANSWERING":
      return worker.use(
        http.post("/api/chat", () => streamChatEvents(startAnswer(() => nextReset.promise))),
      );
    case "CUT_OFF":
      return worker.use(http.post("/api/chat", () => streamChatEvents(startAnswer(noDelay))));
  }
}

/** Undoes `simulate` and `worker.use`. */
export function resetSimulation(): void {
  worker.resetHandlers();
  onlineManager.setOnline(true);
  nextReset.resolve();
  nextReset = Promise.withResolvers();
}

/** Sends the start of an answer, then waits, and never sends the `end` event. */
async function* startAnswer(wait: () => Promise<void>): AsyncGenerator<ChatEvent> {
  yield { name: "text", data: { text: "Ihre tägliche Arbeitszeit " } };
  await wait();
}

/** Tests don't wait for a realistic delay. */
function noDelay(): Promise<void> {
  return Promise.resolve();
}
