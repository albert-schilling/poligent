import { setupWorker } from "msw/browser";
import { test as base } from "vitest";
import { healthHandlers } from "#/health/health-handlers.ts";

const worker = setupWorker(...healthHandlers);

/**
 * Vitest's `test`, with MSW answering network calls.
 * Each test starts from the default handlers; override one with `worker.use(...)`.
 */
export const test = base.extend<{ worker: typeof worker }>({
  worker: [
    // Vitest reads a fixture's dependencies from this pattern; this one has none.
    // oxlint-disable-next-line no-empty-pattern
    async ({}, use) => {
      await worker.start({ quiet: true });
      await use(worker);
      worker.resetHandlers();
      await worker.stop();
    },
    { auto: true },
  ],
});
