import { expect, test } from "@playwright/test";

test("start page shows that the backend is up", async ({ page }) => {
  await page.goto("/");

  await expect(page.getByRole("status")).toHaveText("Backend: UP");
});
