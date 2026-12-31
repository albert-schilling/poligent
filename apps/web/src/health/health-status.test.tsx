import { HttpResponse, http } from "msw";
import { describe, expect } from "vitest";
import { renderWithProviders } from "#/testing/render-with-providers.tsx";
import { test } from "#/testing/test.ts";
import { HealthStatus } from "./health-status.tsx";

describe("HealthStatus", () => {
  test("shows the backend's status", async () => {
    const screen = await renderWithProviders(<HealthStatus />);

    await expect.element(screen.getByRole("status")).toHaveTextContent("Backend: UP");
  });

  test("shows an alert when the backend is unreachable", async ({ worker }) => {
    worker.use(http.get("/actuator/health", () => new HttpResponse(null, { status: 503 })));

    const screen = await renderWithProviders(<HealthStatus />);

    await expect.element(screen.getByRole("alert")).toHaveTextContent("Backend: unreachable");
  });
});
