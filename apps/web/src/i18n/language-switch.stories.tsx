import { expect } from "storybook/test";
import preview from "#.storybook/preview.tsx";
import { LanguageSwitch } from "./language-switch.tsx";

const meta = preview.meta({ component: LanguageSwitch });

/** The UI is in the language of the toolbar, which starts with German. */
export const ToolbarLanguage = meta.story({
  play: async ({ canvas, globals }) => {
    await expect(canvas.getByRole("button", { pressed: true })).toHaveAttribute(
      "lang",
      globals.language,
    );
  },
});

/** The UI is in English, also on this page, which the toolbar doesn't reach. */
export const English = meta.story({
  globals: { language: "en" },
  play: async ({ canvas }) => {
    await expect(canvas.getByRole("group", { name: "Language" })).toBeVisible();
    await expect(canvas.getByRole("button", { pressed: true })).toHaveTextContent("EN");
  },
});
