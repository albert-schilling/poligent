import { test as base } from "vitest";
import { cleanup } from "vitest-browser-react";
import { resetSimulation, worker } from "./msw-worker.ts";
import { resetLanguage } from "./reset-language.ts";

/**
 * Vitest's `test`, with MSW answering network calls.
 * Each test starts from the default handlers; change them with `simulate(...)` or `worker.use(...)`.
 * It also starts without a stored language.
 */
export const test = base.extend<{ worker: typeof worker }>({
  worker: [
    // Vitest reads a fixture's dependencies from this pattern; this one has none.
    // oxlint-disable-next-line no-empty-pattern
    async ({}, use) => {
      await worker.start({ quiet: true });
      await use(worker);
      // Ends open and paused requests first, so none reaches the dev server once MSW stops.
      await cleanup();
      resetSimulation();
      await worker.stop();
      resetLanguage();
    },
    { auto: true },
  ],
});
