import { useTranslation } from "react-i18next";
import { DEFAULT_LANGUAGE, type Language, findLanguage } from "./language.ts";

/** Returns the current language of the UI. The component renders again when it changes. */
export function useLanguage(): Language {
  const { i18n } = useTranslation();

  return findLanguage(i18n.language) ?? DEFAULT_LANGUAGE;
}
