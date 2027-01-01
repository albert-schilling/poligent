import { expect, test } from "vitest";
import { enumKey } from "./enum-key.ts";

test("enumKey returns the value in lower case, also in its type", () => {
  const key: "dual_student" = enumKey("DUAL_STUDENT");

  expect(key).toBe("dual_student");
});
