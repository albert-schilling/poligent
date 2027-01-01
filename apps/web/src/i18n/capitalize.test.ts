import { expect, test } from "vitest";
import { capitalize } from "./capitalize.ts";
import type { Language } from "./language.ts";

test.each<[string, Language, string]>([
  ["civil servant", "en", "Civil servant"],
  ["öffentlicher Dienst", "de", "Öffentlicher Dienst"],
  ["Praktikum", "de", "Praktikum"],
  ["300 staff", "en", "300 staff"],
  ["", "de", ""],
])("capitalize turns '%s' in %s into '%s'", (text, language, result) => {
  expect(capitalize(text, language)).toBe(result);
});
