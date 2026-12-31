import { afterEach, describe, expect, vi } from "vitest";
import { test } from "#/testing/test.ts";
import { LANGUAGE_STORAGE_KEY, readStoredLanguage, storeLanguage } from "./language-storage.ts";

afterEach(() => vi.restoreAllMocks());

/** Lets every access to the storage throw, as a browser that blocks it does. */
function blockStorage() {
  vi.spyOn(window, "localStorage", "get").mockImplementation(() => {
    throw new DOMException("blocked", "SecurityError");
  });
}

describe("readStoredLanguage", () => {
  test("returns the stored choice", () => {
    storeLanguage("en");

    expect(readStoredLanguage()).toBe("en");
  });

  test("returns null without a choice", () => {
    expect(readStoredLanguage()).toBeNull();
  });

  test.for(["en", '{"version":1,"language":"fr"}', '{"version":2,"language":"en"}'])(
    "returns null for %s",
    (text) => {
      localStorage.setItem(LANGUAGE_STORAGE_KEY, text);

      expect(readStoredLanguage()).toBeNull();
    },
  );

  test("returns null when storage is blocked", () => {
    blockStorage();

    expect(readStoredLanguage()).toBeNull();
  });
});

test("storeLanguage doesn't throw when storage is blocked", () => {
  blockStorage();

  expect(() => storeLanguage("en")).not.toThrow();
});
