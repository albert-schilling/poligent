import { expect, test } from "vitest";
import { toLowerCase } from "./to-lower-case.ts";

test("toLowerCase returns the text in lower case, also in its type", () => {
  const text: "dual_student" = toLowerCase("DUAL_STUDENT");

  expect(text).toBe("dual_student");
});
