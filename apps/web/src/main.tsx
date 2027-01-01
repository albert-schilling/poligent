import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { RouterProvider } from "@tanstack/react-router";
import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { I18nextProvider } from "react-i18next";
import { createI18n } from "#/i18n/create-i18n.ts";
import { readStoredLanguage } from "#/i18n/language-storage.ts";
import { resolveLanguage } from "#/i18n/language.ts";
import { router } from "./router.ts";

// Until the backend has the endpoints. A production build drops this block with MSW and the sample data.
if (import.meta.env.DEV) {
  // oxlint-disable-next-line no-restricted-imports -- the only place in the app that loads it
  const { startSimulation } = await import("#/simulation/start-simulation.ts");
  await startSimulation();
}

/** The app's one query cache. */
const queryClient = new QueryClient();

/** The app's one i18next instance. */
const i18n = createI18n(resolveLanguage(readStoredLanguage(), navigator.languages));

/** The element in index.html that React renders into. */
const root = document.getElementById("root");
if (!root) throw new Error("Missing #root element");

createRoot(root).render(
  <StrictMode>
    <I18nextProvider i18n={i18n}>
      <QueryClientProvider client={queryClient}>
        <RouterProvider router={router} />
      </QueryClientProvider>
    </I18nextProvider>
  </StrictMode>,
);
