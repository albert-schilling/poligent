import { HttpResponse, http } from "msw";
import type { Health } from "./fetch-health.ts";

/** Default test responses: the backend is up. */
export const healthHandlers = [
  http.get("/actuator/health", () => HttpResponse.json<Health>({ status: "UP" })),
];
