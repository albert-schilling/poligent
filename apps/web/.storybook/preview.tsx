import addonA11y from "@storybook/addon-a11y";
import addonDocs from "@storybook/addon-docs";
import { definePreview } from "@storybook/react-vite";
import { TestProviders } from "#/testing/providers.tsx";
import { worker } from "#/testing/msw-worker.ts";

export default definePreview({
  addons: [addonDocs(), addonA11y()],
  // Storybook writes docs pages only for stories with this tag.
  tags: ["autodocs"],
  parameters: {
    a11y: {
      // Violations fail the story's test.
      test: "error",
      options: {
        // By default, axe leaves out the WCAG 2.2 rules.
        runOnly: ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa", "best-practice"],
      },
    },
    docs: {
      // Each story gets its own iframe on the docs page, so stories don't share MSW handlers.
      story: { inline: false, height: "6rem" },
    },
  },
  decorators: [
    (Story) => (
      <TestProviders>
        <Story />
      </TestProviders>
    ),
  ],
  beforeAll: async () => {
    await worker.start({ quiet: true });
  },
  beforeEach: () => () => worker.resetHandlers(),
});
