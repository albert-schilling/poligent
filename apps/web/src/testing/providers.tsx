import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { type ReactNode, useState } from "react";

/** The app's providers for tests and stories, with a fresh query cache per mount. */
export function TestProviders({ children }: { children: ReactNode }) {
  const [client] = useState(
    // No retries, so error states show up at once.
    () => new QueryClient({ defaultOptions: { queries: { retry: false } } }),
  );

  return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
}
