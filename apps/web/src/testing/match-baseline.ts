import { afterEach, expect } from "vitest";
import { page } from "vitest/browser";

// Keeps the margins of a story inside the body. Outside, they make every page scroll.
document.body.style.display = "flow-root";

// Runs after the story's play function.
afterEach(async ({ task }) => {
  // Don't write a baseline of a broken story.
  if (task.result?.state === "fail") return;

  const meta = task.meta as { storyId?: string; baseline?: string };
  if (!meta.storyId) throw new Error("Storybook set no story ID, so the story has no baseline.");
  // visual-tests.mjs reads it to find baselines without a story.
  meta.baseline = baselineName(meta.storyId);

  await fitViewport();
  // The page and not the story's element, so dialogs and menus in portals are included.
  await expect(page).toMatchScreenshot(meta.baseline, {
    comparatorOptions: {
      // For pixelmatch, Vitest's default comparator. The browser is always the same, so images are
      // too, and any other color counts. The default of 0.1 misses a gray that is 10% lighter.
      threshold: 0,
      // Also count the edges of letters and shapes, which are ignored by default.
      includeAA: true,
    },
  });
});

/**
 * Turns a story ID into a file name that Vitest keeps as it is. Vitest drops letters such as `ö` and
 * shortens `--`, so two stories could share a file.
 */
function baselineName(storyId: string) {
  return storyId
    .replaceAll(/[^a-z0-9-]/gu, (char) => `_${char.codePointAt(0)?.toString(16)}_`)
    .replaceAll("--", "__");
}

/** Makes the viewport as high as the story, because a screenshot ends at the viewport. */
async function fitViewport() {
  const root = document.documentElement;
  if (root.scrollHeight > innerHeight) await page.viewport(innerWidth, root.scrollHeight);
  if (root.scrollHeight > innerHeight || root.scrollWidth > innerWidth) {
    throw new Error(
      `The screenshot would cut off the story: it needs ${root.scrollWidth}×${root.scrollHeight}px, the viewport has ${innerWidth}×${innerHeight}px.`,
    );
  }
}
