import { expect, test } from "vitest";
import { parseJson } from "./parse-json.ts";

test("returns the parsed value", () => {
  expect(parseJson('{"a":[1]}')).toEqual({ a: [1] });
});

test("throws an error that doesn't quote the text", () => {
  expect(() => parseJson("private")).toThrow(/^The response holds no valid JSON$/);
});
