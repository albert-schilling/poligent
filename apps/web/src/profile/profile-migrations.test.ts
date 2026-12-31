import { describe, expect, test } from "vitest";
import { z } from "zod";
import { type MigrationStep, migrateProfile } from "./profile-migrations.ts";

/** Sample steps: `pensioner` became `isRetired`, which became `retired`. */
const steps: MigrationStep[] = [
  (data) => ({ isRetired: z.object({ pensioner: z.boolean() }).parse(data).pensioner }),
  (data) => ({ retired: z.object({ isRetired: z.unknown() }).parse(data).isRetired }),
];

describe("migrateProfile", () => {
  test("runs several steps in a row", () => {
    expect(migrateProfile({ pensioner: true }, 1, steps)).toEqual({ retired: true });
  });

  test("starts at the step for the stored version", () => {
    expect(migrateProfile({ isRetired: true }, 2, steps)).toEqual({ retired: true });
  });

  test("keeps data of the current version", () => {
    expect(migrateProfile({ retired: true }, 3, steps)).toEqual({ retired: true });
  });

  test("returns null when the result is invalid", () => {
    expect(migrateProfile({ isRetired: "yes" }, 2, steps)).toBeNull();
  });

  test("returns null when a step throws", () => {
    expect(migrateProfile("broken", 1, steps)).toBeNull();
  });
});
