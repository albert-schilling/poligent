import addonA11y from "@storybook/addon-a11y";
import addonDocs from "@storybook/addon-docs";
import { definePreview } from "@storybook/react-vite";
import { DEFAULT_LANGUAGE, LANGUAGES, LANGUAGE_NAMES } from "#/i18n/language.ts";
import { TestProviders } from "#/testing/providers.tsx";
import { resetSimulation, worker } from "#/testing/msw-worker.ts";
import { resetLanguage } from "#/testing/reset-language.ts";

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
  globalTypes: {
    language: {
      description: "Language",
      toolbar: {
        icon: "globe",
        dynamicTitle: true,
        items: LANGUAGES.map((value) => ({ value, title: LANGUAGE_NAMES[value] })),
      },
    },
  },
  initialGlobals: { language: DEFAULT_LANGUAGE },
  decorators: [
    (Story, { globals }) => (
      // The key mounts the story again with the new language.
      <TestProviders key={globals.language} language={globals.language}>
        <Story />
      </TestProviders>
    ),
  ],
  beforeAll: async () => {
    await worker.start({ quiet: true });
  },
  beforeEach: () => () => {
    resetSimulation();
    resetLanguage();
  },
});
