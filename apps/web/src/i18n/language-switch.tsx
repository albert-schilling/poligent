import { useTranslation } from "react-i18next";
import { LANGUAGES, type Language } from "./language.ts";
import { storeLanguage } from "./language-storage.ts";

/** The languages' own names. They are the same in every UI language, so they are no translations. */
const LANGUAGE_NAMES: Record<Language, string> = { de: "Deutsch", en: "English" };

/** Switches the UI between German and English, and stores the choice. */
export function LanguageSwitch() {
  const { t, i18n } = useTranslation("ui");

  function choose(language: Language) {
    storeLanguage(language);
    void i18n.changeLanguage(language);
  }

  return (
    <div role="group" aria-label={t("language")}>
      {LANGUAGES.map((language) => {
        const label = language.toUpperCase();
        const pressed = language === i18n.language;

        return (
          <button
            key={language}
            type="button"
            lang={language}
            aria-label={`${label} – ${LANGUAGE_NAMES[language]}`}
            aria-pressed={pressed}
            // WCAG 2.5.8 asks for at least 24 × 24 px.
            style={{ minWidth: 24, minHeight: 24, fontWeight: pressed ? "bold" : "normal" }}
            onClick={() => choose(language)}
          >
            {label}
          </button>
        );
      })}
    </div>
  );
}
