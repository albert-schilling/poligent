import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import {
  PROFILE_STORAGE_KEY,
  deleteProfile,
  getProfile,
  subscribeToProfile,
  updateProfile,
} from "./profile-store.ts";

beforeEach(deleteProfile);
afterEach(() => {
  vi.restoreAllMocks();
});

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
    ["an older version", '{"version":0,"profile":{"retired":true}}'],
    ["a newer version", '{"version":2,"profile":{"retired":true}}'],
    ["an invalid value", '{"version":1,"profile":{"retired":true,"education":"TEACHER"}}'],
  ])("drops stored data with %s, without logging it", (_, text) => {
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
    vi.spyOn(Storage.prototype, "setItem").mockImplementation(() => {
      throw new DOMException("full", "QuotaExceededError");
    });

    updateProfile({ retired: true });
    updateProfile({ jobSeeking: false });
    expect(getProfile()).toEqual({ retired: true, jobSeeking: false });

    deleteProfile();
    expect(getProfile()).toBeNull();
  });

  test("works when reading the storage is blocked", () => {
    vi.spyOn(window, "localStorage", "get").mockImplementation(() => {
      throw new DOMException("blocked", "SecurityError");
    });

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
