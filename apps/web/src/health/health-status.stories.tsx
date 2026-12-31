import { HttpResponse, delay, http } from "msw";
import preview from "#.storybook/preview.tsx";
import { worker } from "#/testing/msw-worker.ts";
import { HealthStatus } from "./health-status.tsx";

const meta = preview.meta({ component: HealthStatus });

/** The backend answers that it is up. */
export const Up = meta.story({
  play: async ({ canvas }) => {
    await canvas.findByText("Backend: UP");
  },
});

/** The backend has not answered yet. */
export const Checking = meta.story({
  beforeEach: () => {
    worker.use(http.get("/actuator/health", () => delay("infinite")));
  },
  play: async ({ canvas }) => {
    await canvas.findByText("Backend: checking…");
  },
});

/** The backend can't be reached. */
export const Unreachable = meta.story({
  beforeEach: () => {
    worker.use(http.get("/actuator/health", () => new HttpResponse(null, { status: 503 })));
  },
  play: async ({ canvas }) => {
    await canvas.findByText("Backend: unreachable");
  },
});
