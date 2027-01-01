import { afterEach, beforeEach, describe, expect } from "vitest";
import { deleteProfile, updateProfile } from "#/profile/profile-store.ts";
import { simulate } from "#/testing/msw-worker.ts";
import { recordConsole } from "#/testing/record-console.ts";
import { recordRequests } from "#/testing/record-requests.ts";
import { renderQuery } from "#/testing/render-query.tsx";
import { test } from "#/testing/test.ts";
import { useProcedure, useProcedures } from "./use-procedures.ts";

beforeEach(deleteProfile);
afterEach(deleteProfile);

describe("useProcedures", () => {
  test("returns the Procedures matched against the Profile", async () => {
    updateProfile({ education: "APPRENTICE" });
    const { result } = await renderQuery(useProcedures);

    await expect.poll(() => result.current.data).toHaveLength(8);
    expect(result.current.data?.[0]).toMatchObject({ id: "apprentice-pay", match: "YES" });
  });

  test("loads again when the Profile changes", async () => {
    const { result, act } = await renderQuery(useProcedures);
    await expect.poll(() => result.current.data?.[0]?.match).toBe("POSSIBLY");

    await act(() => updateProfile({ education: "APPRENTICE" }));

    await expect.poll(() => result.current.data?.[0]?.match).toBe("YES");
  });

  test("sends the Profile only in the body, and keeps it out of the key and the console", async () => {
    const logs = recordConsole();
    const requests = recordRequests();
    updateProfile({ employment: ["CIVIL_SERVANT"], companySize: { min: 4711 } });

    const { result, listKeys } = await renderQuery(() => [
      useProcedures(),
      useProcedure("working-time"),
    ]);
    await expect.poll(() => result.current.every(({ isSuccess }) => isSuccess)).toBe(true);

    const profile = { employment: ["CIVIL_SERVANT"], companySize: { min: 4711 } };
    expect(requests).toEqual([
      { url: `${location.origin}/api/procedures/matches`, body: { profile } },
      { url: `${location.origin}/api/procedures/working-time/matches`, body: { profile } },
    ]);
    const keys = JSON.stringify(listKeys());
    expect(keys).toContain("working-time");
    expect(keys).not.toMatch(/CIVIL_SERVANT|4711|employment|companySize/);
    expect(logs).toEqual([]);
  });

  test("is empty without Procedures", async () => {
    simulate("EMPTY");
    const { result } = await renderQuery(useProcedures);

    await expect.poll(() => result.current.data).toEqual([]);
  });

  test("fails when the backend does", async () => {
    simulate("ERROR");
    const { result } = await renderQuery(useProcedures);

    await expect.poll(() => result.current.error?.message).toMatch("503");
  });

  test("is pending until the backend answers", async () => {
    simulate("LOADING");
    const requests = recordRequests();
    const { result } = await renderQuery(useProcedures);

    await expect.poll(() => requests).toHaveLength(1);
    expect(result.current).toMatchObject({ status: "pending", fetchStatus: "fetching" });
  });

  test("is paused offline, which is no error", async () => {
    simulate("OFFLINE");
    const { result } = await renderQuery(useProcedures);

    expect(result.current).toMatchObject({ status: "pending", fetchStatus: "paused" });
  });
});

describe("useProcedure", () => {
  test("returns one Procedure with its Effects", async () => {
    updateProfile({ employment: ["EMPLOYEE"] });
    const { result } = await renderQuery(() => useProcedure("pay-transparency"));

    await expect
      .poll(() => result.current.data)
      .toMatchObject({
        legislativeState: "INTRODUCED",
        effects: [
          {
            match: "POSSIBLY",
            affectedGroup: {
              criteria: [
                { attribute: "employment", result: "YES" },
                { attribute: "companySize", result: "UNKNOWN" },
              ],
            },
          },
        ],
      });
  });

  test("returns null for a Procedure that doesn't exist", async () => {
    const { result } = await renderQuery(() => useProcedure("no/such id?"));

    await expect.poll(() => result.current.data).toBeNull();
  });
});
