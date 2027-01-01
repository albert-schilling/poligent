import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { renderHook } from "vitest-browser-react";

/** A query cache whose queries don't retry by default, so errors show up at once. */
function createClient(): QueryClient {
  return new QueryClient({ defaultOptions: { queries: { retry: false } } });
}

/**
 * Renders a hook that queries, and returns the query cache and how to list its keys too.
 * Pass the cache to another call to return to a page.
 */
export async function renderQuery<Result>(useHook: () => Result, client = createClient()) {
  const hook = await renderHook(useHook, {
    wrapper: ({ children }) => (
      <QueryClientProvider client={client}>{children}</QueryClientProvider>
    ),
  });

  function listKeys() {
    return client
      .getQueryCache()
      .getAll()
      .map(({ queryKey }) => queryKey);
  }

  return { ...hook, client, listKeys };
}
