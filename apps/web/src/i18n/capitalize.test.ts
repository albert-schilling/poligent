import { describe, expect } from "vitest";
import { test } from "#/testing/test.ts";
import { CAPITALIZE } from "./capitalize.ts";
import { createI18n } from "./create-i18n.ts";

describe("the capitalize post-processor", () => {
  test("capitalizes the first letter", () => {
    const { t } = createI18n("de");

    expect(t("profile:public_sector", { postProcess: CAPITALIZE })).toBe("Öffentlicher Dienst");
  });

  test("leaves a capital letter and a number alone", () => {
    const { t } = createI18n("de");

    expect(t("profile:employment.intern", { postProcess: CAPITALIZE })).toBe("Praktikum");
    expect(t("profile:staff_count", { count: 300, postProcess: CAPITALIZE })).toBe(
      "300 Beschäftigte",
    );
  });

  test("capitalizes a variable at the start", () => {
    const options = { defaultValue: "{{term}}, 300", term: "ja", postProcess: CAPITALIZE };

    expect(createI18n("de").t("sample", options)).toBe("Ja, 300");
  });

  test("follows the language of the call, not of the instance", () => {
    // Turkish has its own capital i, so it shows which language was used.
    const t = createI18n("de").getFixedT("tr");

    expect(t("sample", { defaultValue: "iş", postProcess: CAPITALIZE })).toBe("İş");
  });
});
