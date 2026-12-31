import { defineConfig } from "@playwright/test";

/** nginx from compose.yaml, which serves the app and forwards backend calls. */
const BASE_URL = "http://localhost:8000";

/** Whether the tests run in CI, where GitHub Actions sets `CI`. */
const CI = Boolean(process.env.CI);

export default defineConfig({
  testDir: "./e2e",
  forbidOnly: CI,
  // CI keeps an HTML report, uploaded when the job fails.
  reporter: CI ? [["github"], ["html", { open: "never" }]] : "list",
  use: { baseURL: BASE_URL },

  // Runs against the whole stack, as users get it: Postgres, the backend and nginx.
  webServer: {
    command: "docker compose up --build",
    cwd: "../..",
    url: `${BASE_URL}/actuator/health`,
    reuseExistingServer: !CI,
    // Building the images takes a few minutes on a cold cache.
    timeout: 10 * 60_000,
    // Compose stops its containers on SIGTERM; the default SIGKILL would leave them running.
    gracefulShutdown: { signal: "SIGTERM", timeout: 30_000 },
  },
});
