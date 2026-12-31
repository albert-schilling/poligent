import { describe, expect } from "vitest";
import { renderWithProviders } from "#/testing/render-with-providers.tsx";
import { test } from "#/testing/test.ts";
import { readStoredLanguage } from "./language-storage.ts";
import { LanguageSwitch } from "./language-switch.tsx";

describe("LanguageSwitch", () => {
  test("switches the language and stores the choice", async () => {
    const screen = await renderWithProviders(<LanguageSwitch />);
    const english = screen.getByRole("button", { name: "EN – English" });
    await expect.element(english).toHaveAttribute("aria-pressed", "false");

    await english.click();

    await expect.element(screen.getByRole("group", { name: "Language" })).toBeVisible();
    await expect.element(english).toHaveAttribute("aria-pressed", "true");
    expect(document.documentElement.lang).toBe("en");
    expect(readStoredLanguage()).toBe("en");
  });

  test("stores nothing before the user chooses", async () => {
    await renderWithProviders(<LanguageSwitch />);

    expect(readStoredLanguage()).toBeNull();
  });
});
