import { readFileSync } from "node:fs";
import satisfies from "spdx-satisfies";
import { expect, test } from "vitest";

const { licenses, urls, exceptions } = JSON.parse(
  readFileSync("tools/allowed-licenses.json", "utf8"),
);

test("every license and exception has a reason", () => {
  const withoutReason = Object.entries({ ...licenses, ...exceptions })
    .filter(([, reason]) => !reason.trim())
    .map(([name]) => name);

  expect(withoutReason).toEqual([]);
});

// With an invalid ID, check-licenses.mjs would report every package.
test.each([...new Set([...Object.keys(licenses), ...Object.values(urls)])])(
  "%s is a valid SPDX ID",
  (id) => {
    // Throws on anything but a single valid ID.
    expect(satisfies(id, [id])).toBe(true);
  },
);
