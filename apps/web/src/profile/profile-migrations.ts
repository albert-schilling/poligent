import { type Profile, profileSchema } from "./profile.ts";

/** Turns stored Profile data of one schema version into the next. The data is not validated yet. */
export type MigrationStep = (data: unknown) => unknown;

/**
 * The steps from version 1 to 2, from 2 to 3, and so on. The current version follows from their number.
 * A schema change that breaks stored Profiles adds a step here, so nobody has to answer again.
 */
export const MIGRATION_STEPS: readonly MigrationStep[] = [];

/** Returns the data as a current Profile, or null when a step fails or the result is invalid. */
export function migrateProfile(
  data: unknown,
  version: number,
  steps: readonly MigrationStep[],
): Profile | null {
  try {
    const migrated = steps.slice(version - 1).reduce((current, step) => step(current), data);

    return profileSchema.safeParse(migrated).data ?? null;
  } catch {
    // Not logged, because the error may quote the data.
    return null;
  }
}
