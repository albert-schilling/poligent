import { DEFAULT_LANGUAGE } from "#/i18n/language.ts";
import { LANGUAGE_STORAGE_KEY } from "#/i18n/language-storage.ts";

/** Removes what a test or story leaves behind when it changes the language. */
export function resetLanguage(): void {
  localStorage.removeItem(LANGUAGE_STORAGE_KEY);
  document.documentElement.lang = DEFAULT_LANGUAGE;
}
