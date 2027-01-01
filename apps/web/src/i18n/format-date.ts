import type { Language } from "./language.ts";

/** The locale that formats dates for each language. British English avoids the month-first order. */
const DATE_LOCALES: Record<Language, string> = { de: "de-DE", en: "en-GB" };

/** Formats a date without a time, such as "2026-03-04", as "04.03.2026" or "4 Mar 2026". */
export function formatDate(date: string, language: Language): string {
  // JavaScript reads such a date as midnight in UTC, so another time zone could show the day before.
  return new Intl.DateTimeFormat(DATE_LOCALES[language], {
    dateStyle: "medium",
    timeZone: "UTC",
  }).format(new Date(date));
}
