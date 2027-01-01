import type { Language } from "./language.ts";

/** Capitalizes the first letter, for a term that stands alone or starts a line. */
export function capitalize(text: string, language: Language): string {
  return text.replace(/^./u, (letter) => letter.toLocaleUpperCase(language));
}
