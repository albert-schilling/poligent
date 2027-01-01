import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { blockStorage } from "#/testing/block-storage.ts";
import { openOtherTab } from "#/testing/open-other-tab.ts";
import { startProfileStore } from "#/testing/start-profile-store.ts";
import {
  PROFILE_STORAGE_KEY,
  deleteProfile,
  getProfile,
  getProfileRevision,
  subscribeToProfile,
  updateProfile,
} from "./profile-store.ts";

beforeEach(deleteProfile);
afterEach(() => {
  vi.restoreAllMocks();
  deleteProfile();
});

function refuseToStore() {
  vi.spyOn(Storage.prototype, "setItem").mockImplementation(() => {
    throw new DOMException("full", "QuotaExceededError");
  });
}

describe("the Profile store", () => {
  test("has no Profile at first", () => {
    expect(getProfile()).toBeNull();
  });

  test("stores every update at once, with a schema version", () => {
    updateProfile({ retired: true });
    updateProfile({ companySize: { min: 10, max: 49 } });

    expect(JSON.parse(localStorage.getItem(PROFILE_STORAGE_KEY) ?? "")).toEqual({
      version: 1,
      profile: { retired: true, companySize: { min: 10, max: 49 } },
    });
  });

  test("keeps a Profile whose attributes are all unknown", () => {
    updateProfile({});

    expect(getProfile()).toEqual({});
  });

  test("returns the same object until the Profile changes", () => {
    updateProfile({ retired: true });

    expect(getProfile()).toBe(getProfile());
  });

  test("has a new revision for each Profile, which doesn't contain it", () => {
    updateProfile({ employment: ["INTERN"] });
    const revision = getProfileRevision();
    expect(getProfileRevision()).toBe(revision);
    expect(revision).not.toContain("INTERN");

    updateProfile({ retired: true });
    expect(getProfileRevision()).not.toBe(revision);
  });

  test("deletes the Profile from storage", () => {
    updateProfile({ retired: true });
    deleteProfile();

    expect(getProfile()).toBeNull();
    expect(localStorage.getItem(PROFILE_STORAGE_KEY)).toBeNull();
  });

  test.each([
    ["broken JSON", '{"version":1,"profile":{"retired"'],
    ["another type", "null"],
    ["no version", '{"profile":{"retired":true}}'],
    ["an unknown version", '{"version":0,"profile":{"retired":true}}'],
    ["a newer version", '{"version":2,"profile":{"retired":true}}'],
    ["an invalid value", '{"version":1,"profile":{"retired":true,"education":"TEACHER"}}'],
  ])("returns no Profile for stored data with %s, without logging it", (_, text) => {
    const logs = (["log", "warn", "error"] as const).map((level) => vi.spyOn(console, level));
    localStorage.setItem(PROFILE_STORAGE_KEY, text);

    expect(getProfile()).toBeNull();
    for (const log of logs) expect(log).not.toHaveBeenCalled();
  });

  test("leaves out unknown attributes from stored data", () => {
    localStorage.setItem(PROFILE_STORAGE_KEY, '{"version":1,"profile":{"retired":true,"age":40}}');

    expect(getProfile()).toEqual({ retired: true });
  });

  test("keeps the Profile in memory when the browser refuses to store it", () => {
    refuseToStore();

    updateProfile({ retired: true });
    updateProfile({ jobSeeking: false });
    expect(getProfile()).toEqual({ retired: true, jobSeeking: false });

    deleteProfile();
    expect(getProfile()).toBeNull();
  });

  test("forgets an unsaved Profile when another tab deletes it, also without a listener", async () => {
    updateProfile({ retired: true });
    refuseToStore();
    updateProfile({ jobSeeking: true });

    openOtherTab().removeItem(PROFILE_STORAGE_KEY);

    await expect.poll(getProfile).toBeNull();
  });

  test("works when reading the storage is blocked", () => {
    blockStorage();

    expect(getProfile()).toBeNull();
    updateProfile({ retired: true });
    expect(getProfile()).toEqual({ retired: true });
    deleteProfile();
    expect(getProfile()).toBeNull();
  });

  test("calls a listener until it unsubscribes", () => {
    const listener = vi.fn();
    const unsubscribe = subscribeToProfile(listener);

    updateProfile({ retired: true });
    deleteProfile();
    expect(listener).toHaveBeenCalledTimes(2);

    unsubscribe();
    updateProfile({ retired: true });
    expect(listener).toHaveBeenCalledTimes(2);
  });
});

describe("the start of the Profile store", () => {
  test.each([
    ["broken JSON", '{"version":1,"profile":{"retired"'],
    ["another type", "null"],
    ["no version", '{"profile":{"retired":true}}'],
    ["an unknown version", '{"version":0,"profile":{"retired":true}}'],
    ["an invalid value", '{"version":1,"profile":{"retired":true,"education":"TEACHER"}}'],
  ])("removes stored data with %s", async (_, text) => {
    localStorage.setItem(PROFILE_STORAGE_KEY, text);

    await startProfileStore();

    expect(localStorage.getItem(PROFILE_STORAGE_KEY)).toBeNull();
  });

  test.each([
    ["a valid Profile", '{"version":1,"profile":{"retired":true}}'],
    ["data of a newer version", '{"version":2,"profile":{"pension":"PARTIAL"}}'],
    ["data of a newer version in another shape", '{"version":2,"answers":[]}'],
  ])("keeps %s", async (_, text) => {
    localStorage.setItem(PROFILE_STORAGE_KEY, text);

    await startProfileStore();

    expect(localStorage.getItem(PROFILE_STORAGE_KEY)).toBe(text);
  });
});
