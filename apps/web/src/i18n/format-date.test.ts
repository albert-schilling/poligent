import { expect, test } from "vitest";
import type { Language } from "./language.ts";
import { formatDate } from "./format-date.ts";

test.each<[Language, string]>([
  ["de", "04.03.2026"],
  ["en", "4 Mar 2026"],
])("formatDate in %s returns '%s'", (language, text) => {
  expect(formatDate("2026-03-04", language)).toBe(text);
});
