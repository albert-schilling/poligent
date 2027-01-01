import { expect, test } from "vitest";
import { recordConsole } from "#/testing/record-console.ts";
import { startSimulation } from "./start-simulation.ts";

/** Sends a made-up Profile and returns the status. */
async function post(path: string): Promise<number> {
  const body = JSON.stringify({ profile: { employment: ["INTERN"] } });
  const response = await fetch(path, { method: "POST", body });
  await response.text();

  return response.status;
}

test("startSimulation logs no request, with or without a handler", async () => {
  const logs = recordConsole();
  await startSimulation();

  expect(await post("/api/procedures/matches")).toBe(200);
  expect(await post("/without-handler")).toBe(404);
  // MSW logs a response after it has arrived, so another request gives it the time.
  await post("/without-handler");

  expect(logs).toEqual([]);
});
