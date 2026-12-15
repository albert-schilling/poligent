import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import type { ReactNode } from "react";
import { render } from "vitest-browser-react";

/** Renders a component with the app's providers and a fresh query cache. */
export function renderWithProviders(ui: ReactNode) {
  // No retries, so error states show up at once.
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });

  return render(<QueryClientProvider client={client}>{ui}</QueryClientProvider>);
}
