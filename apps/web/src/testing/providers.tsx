import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { type ReactNode, useState } from "react";
import { I18nextProvider } from "react-i18next";
import { createI18n } from "#/i18n/create-i18n.ts";
import { DEFAULT_LANGUAGE, type Language } from "#/i18n/language.ts";

/** What the providers for tests and stories take. */
type TestProvidersProps = { children: ReactNode; language?: Language };

/** The app's providers for tests and stories, with a fresh query cache and i18next per mount. */
export function TestProviders({ children, language = DEFAULT_LANGUAGE }: TestProvidersProps) {
  const [client] = useState(
    // No retries, so error states show up at once.
    () => new QueryClient({ defaultOptions: { queries: { retry: false } } }),
  );
  const [i18n] = useState(() => createI18n(language));

  return (
    <I18nextProvider i18n={i18n}>
      <QueryClientProvider client={client}>{children}</QueryClientProvider>
    </I18nextProvider>
  );
}
