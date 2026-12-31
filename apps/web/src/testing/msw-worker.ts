import { setupWorker } from "msw/browser";
import { healthHandlers } from "#/health/health-handlers.ts";

/** Answers network calls in tests and stories, with every feature's default handlers. */
export const worker = setupWorker(...healthHandlers);
