import { vi } from "vitest";

/**
 * Lets every access to the storage throw, as a browser that blocks it does.
 * Undo it with `vi.restoreAllMocks()` in an `afterEach`.
 */
export function blockStorage(): void {
  vi.spyOn(window, "localStorage", "get").mockImplementation(() => {
    throw new DOMException("blocked", "SecurityError");
  });
}
