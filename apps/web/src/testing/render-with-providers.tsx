import type { ReactNode } from "react";
import { render } from "vitest-browser-react";
import { TestProviders } from "./providers.tsx";

/** Renders a component with the app's providers and German texts. */
export function renderWithProviders(ui: ReactNode) {
  return render(<TestProviders>{ui}</TestProviders>);
}
