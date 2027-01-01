import { afterEach, describe, expect, vi } from "vitest";
import { blockStorage } from "#/testing/block-storage.ts";
import { test } from "#/testing/test.ts";
import { LANGUAGE_STORAGE_KEY, readStoredLanguage, storeLanguage } from "./language-storage.ts";

afterEach(() => vi.restoreAllMocks());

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
