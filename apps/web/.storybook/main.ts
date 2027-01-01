import { defineMain } from "@storybook/react-vite/node";
import { msw } from "msw/vite";

export default defineMain({
  framework: "@storybook/react-vite",
  stories: ["../src/**/*.stories.tsx"],
  addons: ["@storybook/addon-docs", "@storybook/addon-a11y", "@storybook/addon-vitest"],
  // Writes MSW's service worker into the built Storybook. The plugin from vite.config.ts only serves it.
  viteFinal: (config) => ({
    ...config,
    plugins: [...(config.plugins ?? []), msw({ mode: "worker-only" })],
  }),
  // Storybook sends usage data by default.
  core: { disableTelemetry: true },
});
