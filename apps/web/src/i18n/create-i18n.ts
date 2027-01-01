import { type i18n, createInstance } from "i18next";
import { capitalizeProcessor } from "./capitalize.ts";
import { DEFAULT_LANGUAGE, type Language } from "./language.ts";
import { TRANSLATIONS } from "./translations.ts";

declare module "i18next" {
  /**
   * Types the keys. The other values repeat the options below.
   * Without a `defaultNS` that exists, `useTranslation()` without a namespace would accept any key.
   */
  interface CustomTypeOptions {
    resources: (typeof TRANSLATIONS)["de"];
    defaultNS: "ui";
    pluralSeparator: "__";
    contextSeparator: "__";
  }
}

/** Returns i18next with all texts. `<html lang>` follows its language from the start. */
export function createI18n(language: Language): i18n {
  const i18n = createInstance().use(capitalizeProcessor);

  i18n.on("languageChanged", (changed) => {
    document.documentElement.lang = changed;
  });

  // All texts are bundled, so i18next is ready when this returns, not only when the promise resolves.
  void i18n.init({
    lng: language,
    fallbackLng: DEFAULT_LANGUAGE,
    resources: TRANSLATIONS,
    defaultNS: "ui",
    // With the default `_`, `reason` would pass as a plural of the key `reason_other`.
    pluralSeparator: "__",
    contextSeparator: "__",
    // React escapes all text already.
    interpolation: { escapeValue: false },
  });

  return i18n;
}
