import { expect, test } from "vitest";
import { findViolations } from "./check-licenses.mjs";

function check(license, { exceptions = {} } = {}) {
  const packages = { [license]: [{ name: "@scope/lib", versions: ["1.0.0", "2.0.0"] }] };
  return findViolations(packages, { licenses: { MIT: "", ISC: "" }, exceptions });
}

test.each(["MIT", "(MIT OR GPL-3.0-only)", "MIT AND ISC"])("allows %s", (license) => {
  expect(check(license)).toEqual([]);
});

test.each([
  "GPL-3.0-only",
  "MIT AND GPL-3.0-only",
  // What pnpm reports for a package without a license or missing from its store.
  "Unknown",
  "UNLICENSED",
  "SEE LICENSE IN LICENSE.md",
  "BSD",
])("names every version of a package with %s", (license) => {
  expect(check(license)).toEqual([`@scope/lib@1.0.0: ${license}`, `@scope/lib@2.0.0: ${license}`]);
});

test("an exception covers only the version it names", () => {
  const exceptions = { "@scope/lib@1.0.0": "The license is MIT, but only its README says so." };

  expect(check("Unknown", { exceptions })).toEqual(["@scope/lib@2.0.0: Unknown"]);
});
