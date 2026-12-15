import { createFileRoute } from "@tanstack/react-router";
import { HealthStatus } from "#/health/health-status.tsx";

export const Route = createFileRoute("/")({ component: HomePage });

/** Start page. For now it only shows whether the backend is up. */
function HomePage() {
  return <HealthStatus />;
}
