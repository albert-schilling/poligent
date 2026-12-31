import { readFileSync } from "node:fs";
import { expect, test } from "vitest";

// Dependabot updates the image but not .node-version, which CI and developers use.
test("the web image has the Node version in .node-version", () => {
  const nodeVersion = readFileSync(".node-version", "utf8").trim();
  const dockerfile = readFileSync("apps/web/Dockerfile", "utf8");
  const imageVersions = [...dockerfile.matchAll(/^FROM node:([\d.]+)-/gm)].map((match) => match[1]);

  expect(imageVersions).toEqual([nodeVersion]);
});
