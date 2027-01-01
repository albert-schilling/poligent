import { z } from "zod";
import { LANGUAGES, type Language } from "./language.ts";

/** The `localStorage` key that holds the language the user chose. */
export const LANGUAGE_STORAGE_KEY = "poligent.language";

/** Checks the stored choice. */
const storedChoiceSchema = z.object({ version: z.literal(1), language: z.enum(LANGUAGES) });

/** Returns the language the user chose, or null when there is no usable choice or storage is blocked. */
export function readStoredLanguage(): Language | null {
  try {
    const text = localStorage.getItem(LANGUAGE_STORAGE_KEY);

    return text === null ? null : storedChoiceSchema.parse(JSON.parse(text)).language;
  } catch {
    return null;
  }
}

/** Stores the language the user chose. */
export function storeLanguage(language: Language): void {
  const choice: z.infer<typeof storedChoiceSchema> = { version: 1, language };

  try {
    localStorage.setItem(LANGUAGE_STORAGE_KEY, JSON.stringify(choice));
  } catch {
    // Storage is blocked or full. The choice then lasts until the page reloads.
  }
}
