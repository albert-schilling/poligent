import { describe, expect, test } from "vitest";
import { createI18n } from "#/i18n/create-i18n.ts";
import type { CompanySize, Profile, ProfileAttribute } from "./profile.ts";
import { describeAnswer, summarizeProfile } from "./profile-text.ts";

const german = createI18n("de").getFixedT("de", "profile");
const english = createI18n("en").getFixedT("en", "profile");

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
      "Self-employed or freelancer · Caring for relatives",
      { employment: ["SELF_EMPLOYED"], caringForRelatives: true },
    ],
    [
      "Employee, intern · Student · 10–49 staff · Public sector · Job-seeking · Retired",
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
    expect(summarizeProfile(profile, english, "en")).toBe(summary);
  });
});

test("summarizeProfile and describeAnswer follow the language", () => {
  expect(summarizeProfile(employee, german, "de")).toBe("Angestellt · 300 Beschäftigte");
  expect(describeAnswer(employee, "education", german, "de")).toBe("Nichts davon");
  expect(describeAnswer({}, "retired", german, "de")).toBe("Nicht angegeben");
  expect(describeAnswer({ employment: ["EMPLOYEE", "INTERN"] }, "employment", german, "de")).toBe(
    "Angestellt, Praktikum",
  );
});

describe("describeAnswer", () => {
  test.each<[ProfileAttribute, Profile, string]>([
    ["employment", { employment: ["EMPLOYEE", "INTERN"] }, "Employee, intern"],
    ["education", employee, "None"],
    ["companySize", employee, "300 staff"],
    ["publicSector", { publicSector: true }, "Yes"],
    ["retired", employee, "No"],
    ["employment", {}, "Unknown"],
    ["jobSeeking", {}, "Unknown"],
  ])("describes %s of %j as '%s'", (attribute, profile, answer) => {
    expect(describeAnswer(profile, attribute, english, "en")).toBe(answer);
  });
});

describe("a company size", () => {
  test.each<[CompanySize, string, string]>([
    [{ min: 1, max: 1 }, "1 beschäftigte Person", "1 staff member"],
    [{ min: 1200, max: 1200 }, "1.200 Beschäftigte", "1,200 staff"],
    [{ min: 10, max: 49 }, "10–49 Beschäftigte", "10–49 staff"],
    [{ min: 250 }, "250 oder mehr Beschäftigte", "250 or more staff"],
    [{ max: 9 }, "9 oder weniger Beschäftigte", "9 or fewer staff"],
  ])("%j reads '%s' and '%s'", (companySize, inGerman, inEnglish) => {
    expect(describeAnswer({ companySize }, "companySize", german, "de")).toBe(inGerman);
    expect(describeAnswer({ companySize }, "companySize", english, "en")).toBe(inEnglish);
  });
});
