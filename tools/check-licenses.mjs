// Fails when an npm package has a license that tools/allowed-licenses.json doesn't allow.
// Gradle's licensee task checks the backend against the same file (apps/api/build.gradle.kts).
import { execFileSync } from "node:child_process";
import { readFileSync } from "node:fs";
import satisfies from "spdx-satisfies";

/**
 * Lists the packages whose license is not allowed, as "name@version: license".
 *
 * @param {Record<string, { name: string, versions: string[] }[]>} packagesByLicense
 *   The output of `pnpm licenses list --json`.
 * @param {{ licenses: Record<string, string>, exceptions: Record<string, string> }} allowed
 *   Reasons by SPDX ID and by "name@version".
 */
export function findViolations(packagesByLicense, { licenses, exceptions }) {
  return Object.entries(packagesByLicense)
    .filter(([license]) => !isAllowed(license, Object.keys(licenses)))
    .flatMap(([license, packages]) =>
      packages.flatMap(({ name, versions }) =>
        versions
          .map((version) => `${name}@${version}`)
          .filter((id) => !Object.hasOwn(exceptions, id))
          .map((id) => `${id}: ${license}`),
      ),
    );
}

function isAllowed(license, allowedIds) {
  try {
    return satisfies(license, allowedIds);
  } catch {
    // Not an SPDX expression, such as "Unknown" for a package without a license.
    return false;
  }
}

if (import.meta.main) {
  const allowed = JSON.parse(readFileSync("tools/allowed-licenses.json", "utf8"));
  const output = execFileSync("pnpm", ["licenses", "list", "--recursive", "--json"], {
    encoding: "utf8",
    maxBuffer: Infinity,
  });
  const packagesByLicense = JSON.parse(output);
  const violations = findViolations(packagesByLicense, allowed);

  if (Object.keys(packagesByLicense).length === 0) {
    console.error("pnpm lists no packages. Run `pnpm install` first.");
    process.exitCode = 1;
  } else if (violations.length > 0) {
    console.error(`Licenses not allowed in tools/allowed-licenses.json:\n${violations.join("\n")}`);
    process.exitCode = 1;
  } else {
    console.log("All npm packages have an allowed license.");
  }
}
