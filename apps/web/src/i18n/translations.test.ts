import { expect, test } from "vitest";
import { TRANSLATIONS } from "./translations.ts";

/** Returns each key with the variables of its text, such as "profile.staff_count__one {{count, number}}". */
function listKeys(value: object | string, path: string[] = []): string[] {
  if (typeof value === "string") {
    const variables = value.match(/\{\{.*?\}\}/g) ?? [];

    return [[path.join("."), ...variables.toSorted()].join(" ")];
  }

  return Object.entries(value).flatMap(([key, child]) => listKeys(child, [...path, key]));
}

test("both languages have the same keys and variables", () => {
  expect(listKeys(TRANSLATIONS.en).toSorted()).toEqual(listKeys(TRANSLATIONS.de).toSorted());
});
