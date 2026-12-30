import type { ReactNode } from "react";
import { render } from "vitest-browser-react";
import { TestProviders } from "./test-providers.tsx";

/** Renders a component with the app's providers and a fresh query cache. */
export function renderWithProviders(ui: ReactNode) {
  return render(<TestProviders>{ui}</TestProviders>);
}
