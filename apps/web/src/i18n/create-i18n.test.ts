import { describe, expect } from "vitest";
import { test } from "#/testing/test.ts";
import { createI18n } from "./create-i18n.ts";

describe("createI18n", () => {
  test("has the texts at once", () => {
    expect(createI18n("en").t("ui:language")).toBe("Language");
  });

  test("keeps <html lang> in step with the language", async () => {
    const i18n = createI18n("en");
    expect(document.documentElement.lang).toBe("en");

    await i18n.changeLanguage("de");
    expect(document.documentElement.lang).toBe("de");
  });

  test("rejects a key that doesn't exist in the type check", () => {
    const { t } = createI18n("de");

    // @ts-expect-error The key is misspelt.
    expect(t("ui:langauge")).toBe("langauge");
    // @ts-expect-error `staff_count_or` is only the start of a key.
    expect(t("profile:staff_count_or")).toBe("staff_count_or");
  });
});
