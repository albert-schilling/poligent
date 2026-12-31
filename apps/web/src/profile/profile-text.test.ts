import { describe, expect, test } from "vitest";
import type { Profile, ProfileAttribute } from "./profile.ts";
import { type ProfileWording, describeAnswer, summarizeProfile } from "./profile-text.ts";

const wording: ProfileWording = {
  employment: {
    EMPLOYEE: "Employee",
    INTERN: "Intern",
    CIVIL_SERVANT: "Civil servant",
    SELF_EMPLOYED: "Self-employed",
    EMPLOYER: "Employer",
  },
  education: {
    NONE: "None",
    PUPIL: "Pupil",
    APPRENTICE: "Apprentice",
    DUAL_STUDENT: "Dual student",
    STUDENT: "Student",
  },
  companySize: ({ min, max }) => (min === max ? `${min} staff` : `${min ?? 0}–${max ?? "∞"} staff`),
  yes: "Yes",
  no: "No",
  unknown: "Unknown",
  summary: {
    publicSector: "Public sector",
    jobSeeking: "Job-seeking",
    retired: "Retired",
    caringForRelatives: "Caring for relatives",
  },
};

const employee: Profile = {
  employment: ["EMPLOYEE"],
  education: "NONE",
  companySize: { min: 300, max: 300 },
  publicSector: false,
  jobSeeking: false,
  retired: false,
  caringForRelatives: false,
};

describe("summarizeProfile", () => {
  test.each<[string, Profile]>([
    ["Employee · 300 staff", employee],
    ["", {}],
    [
      "Self-employed · Caring for relatives",
      { employment: ["SELF_EMPLOYED"], caringForRelatives: true },
    ],
    [
      "Employee · Intern · Student · 10–49 staff · Public sector · Job-seeking · Retired",
      {
        employment: ["EMPLOYEE", "INTERN"],
        education: "STUDENT",
        companySize: { min: 10, max: 49 },
        publicSector: true,
        jobSeeking: true,
        retired: true,
      },
    ],
  ])("returns '%s'", (summary, profile) => {
    expect(summarizeProfile(profile, wording)).toBe(summary);
  });
});

describe("describeAnswer", () => {
  test.each<[ProfileAttribute, Profile, string]>([
    ["employment", { employment: ["EMPLOYEE", "INTERN"] }, "Employee, Intern"],
    ["education", employee, "None"],
    ["companySize", employee, "300 staff"],
    ["publicSector", { publicSector: true }, "Yes"],
    ["retired", employee, "No"],
    ["employment", {}, "Unknown"],
    ["jobSeeking", {}, "Unknown"],
  ])("describes %s of %j as '%s'", (attribute, profile, answer) => {
    expect(describeAnswer(profile, attribute, wording)).toBe(answer);
  });
});
