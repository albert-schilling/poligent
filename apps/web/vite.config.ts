import { storybookTest } from "@storybook/addon-vitest/vitest-plugin";
import { tanstackRouter } from "@tanstack/router-plugin/vite";
import react from "@vitejs/plugin-react";
import { playwright } from "@vitest/browser-playwright";
import { join } from "node:path";
import { type TestProjectInlineConfiguration, defineConfig } from "vitest/config";

// Set by visual-tests.mjs, which starts this browser in Docker.
const visualTestsBrowser = process.env.VISUAL_TESTS_BROWSER;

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
      provider: playwright({
        // A zone west of UTC, so a test fails when a date without a time shows the day before.
        contextOptions: { timezoneId: "America/New_York" },
        ...(visualTestsBrowser && {
          // The browser reaches Vitest's server through this connection.
          connectOptions: { wsEndpoint: visualTestsBrowser, exposeNetwork: "<loopback>" },
        }),
      }),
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
      // Without that browser, the project doesn't exist, so `vitest` and Storybook never run it.
      ...(visualTestsBrowser ? [visualProject()] : []),
    ],
  },
}));

/** Compares a screenshot of each story with its baseline. */
function visualProject(): TestProjectInlineConfiguration {
  return {
    extends: true,
    plugins: [storybookTest()],
    test: {
      name: "visual",
      setupFiles: ["src/testing/match-baseline.ts"],
      // Storybook's plugin turns this off, and then no image can be written.
      api: { allowWrite: true },
      browser: {
        expect: {
          toMatchScreenshot: {
            // The default name holds the platform of Vitest, which can differ from the browser's.
            resolveScreenshotPath: ({ root, testFileDirectory, testFileName, arg, ext }) =>
              join(root, testFileDirectory, "__screenshots__", testFileName, `${arg}${ext}`),
          },
        },
      },
    },
  };
}
