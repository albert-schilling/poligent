import { delay } from "msw";
import { setupWorker } from "msw/browser";
import { createSimulationHandlers } from "./simulation-handlers.ts";

/** Answers the app's requests in the dev server. Every other request goes to the backend as usual. */
export async function startSimulation(): Promise<void> {
  const worker = setupWorker(...createSimulationHandlers(delay));

  await worker.start({
    // Otherwise MSW logs every request with its body, which holds the Profile.
    quiet: true,
    // The warning about a request without a handler would log its body too, even with `quiet`.
    onUnhandledFrame: "bypass",
  });
}
