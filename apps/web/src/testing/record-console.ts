import { onTestFinished, vi } from "vitest";

/** The ways to write to the console, including the one MSW logs requests with. */
const LOG_METHODS = ["debug", "log", "info", "warn", "error", "groupCollapsed"] as const;

/** Records the arguments of every call to the console until the test ends, instead of printing them. */
export function recordConsole(): unknown[][] {
  const logs: unknown[][] = [];

  for (const method of LOG_METHODS) {
    const spy = vi.spyOn(console, method).mockImplementation((...args) => logs.push(args));
    onTestFinished(() => spy.mockRestore());
  }

  return logs;
}
