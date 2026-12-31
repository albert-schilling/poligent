import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { startProfileStore } from "#/testing/start-profile-store.ts";
import type { MigrationStep } from "./profile-migrations.ts";
import { PROFILE_STORAGE_KEY, deleteProfile } from "./profile-store.ts";

// The app has no migration step yet, so this file gives the store a sample one.
vi.mock("./profile-migrations.ts", async (importOriginal) => {
  const steps: MigrationStep[] = [(data) => ({ retired: data === "PENSIONER" || data })];

  return { ...(await importOriginal<object>()), MIGRATION_STEPS: steps };
});

const oldText = '{"version":1,"profile":"PENSIONER"}';
const newText = '{"version":2,"profile":{"retired":true}}';

beforeEach(deleteProfile);
afterEach(() => {
  vi.restoreAllMocks();
  deleteProfile();
});

describe("the start of the Profile store with an older version", () => {
  test("stores the migrated Profile", async () => {
    localStorage.setItem(PROFILE_STORAGE_KEY, oldText);

    const store = await startProfileStore();

    expect(localStorage.getItem(PROFILE_STORAGE_KEY)).toBe(newText);
    expect(store.getProfile()).toEqual({ retired: true });
  });

  test("returns the migrated Profile when the browser refuses to store it", async () => {
    localStorage.setItem(PROFILE_STORAGE_KEY, oldText);
    vi.spyOn(Storage.prototype, "setItem").mockImplementation(() => {
      throw new DOMException("full", "QuotaExceededError");
    });

    const store = await startProfileStore();

    expect(localStorage.getItem(PROFILE_STORAGE_KEY)).toBe(oldText);
    expect(store.getProfile()).toEqual({ retired: true });
  });

  test("removes data that is invalid after the migration", async () => {
    localStorage.setItem(PROFILE_STORAGE_KEY, '{"version":1,"profile":"UNCLEAR"}');

    await startProfileStore();

    expect(localStorage.getItem(PROFILE_STORAGE_KEY)).toBeNull();
  });
});

test("reading an older Profile doesn't change the storage", async () => {
  const store = await startProfileStore();
  localStorage.setItem(PROFILE_STORAGE_KEY, oldText);

  expect(store.getProfile()).toEqual({ retired: true });
  expect(localStorage.getItem(PROFILE_STORAGE_KEY)).toBe(oldText);
});
