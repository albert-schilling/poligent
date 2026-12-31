import { defineMain } from "@storybook/react-vite/node";

export default defineMain({
  framework: "@storybook/react-vite",
  stories: ["../src/**/*.stories.tsx"],
  addons: ["@storybook/addon-docs", "@storybook/addon-a11y", "@storybook/addon-vitest"],
  // MSW's service worker.
  staticDirs: ["../test-public"],
  // Storybook sends usage data by default.
  core: { disableTelemetry: true },
});
