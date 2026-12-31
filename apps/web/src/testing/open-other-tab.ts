import { onTestFinished } from "vitest";

/**
 * Returns the `localStorage` of another document until the test ends.
 * Its changes send a `storage` event to this document, as those of another tab do.
 */
export function openOtherTab(): Storage {
  const frame = document.body.appendChild(document.createElement("iframe"));
  onTestFinished(() => frame.remove());

  if (!frame.contentWindow) throw new Error("The iframe has no window");

  return frame.contentWindow.localStorage;
}
