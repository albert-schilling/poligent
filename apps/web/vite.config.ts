import { storybookTest } from "@storybook/addon-vitest/vitest-plugin";
import { tanstackRouter } from "@tanstack/router-plugin/vite";
import react from "@vitejs/plugin-react";
import { playwright } from "@vitest/browser-playwright";
import { defineConfig } from "vitest/config";

export default defineConfig(({ mode }) => ({
  // The router plugin must come before the React plugin.
  plugins: [tanstackRouter({ target: "react", autoCodeSplitting: true }), react()],

  // Tests get MSW's service worker; production builds don't ship it.
  publicDir: mode === "test" ? "test-public" : "public",

  server: {
    // Same paths as nginx in production, so the app only calls relative URLs.
    proxy: { "/actuator": "http://localhost:8080", "/api": "http://localhost:8080" },
  },

  test: {
    browser: {
      enabled: true,
      // A zone west of UTC, so a test fails when a date without a time shows the day before.
      provider: playwright({ contextOptions: { timezoneId: "America/New_York" } }),
      headless: true,
      instances: [{ browser: "chromium" }],
    },
    projects: [
      { extends: true, test: { name: "unit" } },
      {
        extends: true,
        // Turns each story into a test.
        plugins: [storybookTest()],
        test: { name: "storybook" },
      },
    ],
  },
}));
