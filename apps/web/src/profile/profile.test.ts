import { describe, expect, test } from "vitest";
import { changeProfile, companySizeSchema, profileSchema } from "./profile.ts";

describe("profileSchema", () => {
  test.each([
    {},
    { education: "NONE" },
    {
      employment: ["EMPLOYEE", "SELF_EMPLOYED"],
      education: "STUDENT",
      companySize: { min: 300, max: 300 },
      publicSector: false,
      jobSeeking: false,
      retired: true,
      caringForRelatives: true,
    },
  ])("accepts %j", (profile) => {
    expect(profileSchema.parse(profile)).toEqual(profile);
  });

  test.each([
    { employment: "EMPLOYEE" },
    { employment: [] },
    { employment: ["EMPLOYEE", "EMPLOYEE"] },
    { employment: ["PILOT"] },
    { education: "TEACHER" },
    { retired: "yes" },
    { retired: null },
  ])("rejects %j", (profile) => {
    expect(profileSchema.safeParse(profile).success).toBe(false);
  });
});

describe("companySizeSchema", () => {
  test.each([{ min: 1, max: 1 }, { min: 10, max: 49 }, { min: 1000 }, { max: 9 }])(
    "accepts %j",
    (size) => {
      expect(companySizeSchema.safeParse(size).success).toBe(true);
    },
  );

  test.each([
    {},
    { min: 50, max: 10 },
    { min: 0 },
    { max: 0 },
    { min: -1 },
    { min: 1.5 },
    { min: Number.NaN },
  ])("rejects %j", (size) => {
    expect(companySizeSchema.safeParse(size).success).toBe(false);
  });
});

describe("changeProfile", () => {
  test("changes only the given attributes", () => {
    const profile = changeProfile({ retired: true, jobSeeking: true }, { jobSeeking: false });

    expect(profile).toEqual({ retired: true, jobSeeking: false });
  });

  test("makes an attribute unknown again", () => {
    const profile = changeProfile(
      { employment: ["INTERN"], retired: true, jobSeeking: true },
      { employment: [], retired: undefined },
    );

    expect(profile).toStrictEqual({ jobSeeking: true });
  });

  test("rejects an invalid value without repeating it", () => {
    expect(() => changeProfile({}, { companySize: { min: -77 } })).toThrow(
      /^The Profile change has an invalid value$/,
    );
  });
});
