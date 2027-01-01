import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { renderHook } from "vitest-browser-react";

/** Renders a hook that queries, and returns the query cache too. Queries don't retry by default. */
export async function renderQuery<Result>(useHook: () => Result) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const hook = await renderHook(useHook, {
    wrapper: ({ children }) => (
      <QueryClientProvider client={client}>{children}</QueryClientProvider>
    ),
  });

  return { ...hook, client };
}
