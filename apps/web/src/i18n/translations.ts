import deProfile from "./locales/de/profile.json";
import deUi from "./locales/de/ui.json";
import enProfile from "./locales/en/profile.json";
import enUi from "./locales/en/ui.json";
import type { Language } from "./language.ts";

/** The German texts, one namespace per domain. The types of the keys come from them. */
const GERMAN = { profile: deProfile, ui: deUi };

/** The texts of every namespace. A language that lacks a key fails the type check. */
export const TRANSLATIONS: Record<Language, typeof GERMAN> = {
  de: GERMAN,
  en: { profile: enProfile, ui: enUi },
};
