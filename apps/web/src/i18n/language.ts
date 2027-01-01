/** The languages of the UI, in the order the user sees them. */
export const LANGUAGES = ["de", "en"] as const;

/** One language of the UI. */
export type Language = (typeof LANGUAGES)[number];

/** The languages' own names. They are the same in every UI language, so they are no translations. */
export const LANGUAGE_NAMES: Record<Language, string> = { de: "Deutsch", en: "English" };

/** The language when nothing else decides. `index.html` starts with it too. */
export const DEFAULT_LANGUAGE: Language = "de";

/** Returns the stored choice, else the first browser language the UI has, else the default. */
export function resolveLanguage(
  stored: Language | null,
  browserLanguages: readonly string[],
): Language {
  return stored ?? browserLanguages.map(findLanguage).find(Boolean) ?? DEFAULT_LANGUAGE;
}

/** Returns the UI language of a tag such as "de-AT", which is "de". */
export function findLanguage(tag: string): Language | undefined {
  const [code] = tag.toLowerCase().split("-");

  return LANGUAGES.find((language) => language === code);
}
