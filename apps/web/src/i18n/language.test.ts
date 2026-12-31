import { describe, expect, test } from "vitest";
import { type Language, resolveLanguage } from "./language.ts";

describe("resolveLanguage", () => {
  test.each<[string, Language | null, string[], Language]>([
    ["the stored choice wins over the browser", "de", ["en-US"], "de"],
    ["the browser language decides without a stored choice", null, ["en"], "en"],
    ["the region doesn't matter", null, ["en-AU"], "en"],
    ["the case doesn't matter", null, ["EN-us"], "en"],
    ["the first language we have wins", null, ["fr-FR", "en-GB", "de-DE"], "en"],
    ["Austrian German comes before English", null, ["de-AT", "en"], "de"],
    ["a longer code that starts the same is another language", null, ["enm"], "de"],
    ["German is the default for other languages", null, ["fr", "tr-TR"], "de"],
    ["German is the default without browser languages", null, [], "de"],
  ])("%s", (_, stored, browserLanguages, language) => {
    expect(resolveLanguage(stored, browserLanguages)).toBe(language);
  });
});
