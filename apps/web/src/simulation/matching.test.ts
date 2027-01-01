import { describe, expect, test } from "vitest";
import type { Criterion, CriterionResult, Match } from "#/procedures/procedure.ts";
import type { CompanySize, Profile } from "#/profile/profile.ts";
import { checkCriterion, matchEffect } from "./matching.ts";

/** A Criterion on the company size. */
type CompanySizeCriterion = Extract<Criterion, { attribute: "companySize" }>;

describe("checkCriterion", () => {
  test.each<[Criterion, Profile, CriterionResult]>([
    [
      { attribute: "employment", operator: "CONTAINS", value: "EMPLOYEE" },
      { employment: ["INTERN", "EMPLOYEE"] },
      "YES",
    ],
    [
      { attribute: "employment", operator: "CONTAINS", value: "EMPLOYEE" },
      { employment: ["EMPLOYER"] },
      "NO",
    ],
    [{ attribute: "employment", operator: "CONTAINS", value: "EMPLOYEE" }, {}, "UNKNOWN"],
    [
      { attribute: "employment", operator: "NOT_CONTAINS", value: "CIVIL_SERVANT" },
      { employment: ["EMPLOYEE"] },
      "YES",
    ],
    [
      { attribute: "employment", operator: "NOT_CONTAINS", value: "CIVIL_SERVANT" },
      { employment: ["CIVIL_SERVANT"] },
      "NO",
    ],
    [{ attribute: "employment", operator: "NOT_CONTAINS", value: "CIVIL_SERVANT" }, {}, "UNKNOWN"],
    [
      { attribute: "education", operator: "EQ", value: "APPRENTICE" },
      { education: "APPRENTICE" },
      "YES",
    ],
    [{ attribute: "education", operator: "EQ", value: "APPRENTICE" }, { education: "NONE" }, "NO"],
    [{ attribute: "education", operator: "NEQ", value: "PUPIL" }, { education: "NONE" }, "YES"],
    [{ attribute: "education", operator: "NEQ", value: "PUPIL" }, {}, "UNKNOWN"],
    [{ attribute: "retired", operator: "EQ", value: true }, { retired: true }, "YES"],
    [{ attribute: "retired", operator: "EQ", value: true }, { retired: false }, "NO"],
    [{ attribute: "retired", operator: "EQ", value: true }, {}, "UNKNOWN"],
    [{ attribute: "publicSector", operator: "NEQ", value: true }, { publicSector: false }, "YES"],
  ])("compares %o with %o: %s", (criterion, profile, result) => {
    expect(checkCriterion(criterion, profile)).toBe(result);
  });

  test.each<[CompanySize, CompanySizeCriterion["operator"], number, CriterionResult]>([
    [{ min: 16, max: 49 }, "GT", 15, "YES"],
    [{ min: 15, max: 49 }, "GT", 15, "UNKNOWN"],
    [{ min: 10, max: 15 }, "GT", 15, "NO"],
    [{ min: 50, max: 249 }, "GTE", 50, "YES"],
    [{ min: 49, max: 50 }, "GTE", 50, "UNKNOWN"],
    [{ min: 10, max: 49 }, "GTE", 50, "NO"],
    [{ min: 10, max: 49 }, "LT", 50, "YES"],
    [{ min: 10, max: 50 }, "LT", 50, "UNKNOWN"],
    [{ min: 50, max: 249 }, "LT", 50, "NO"],
    [{ min: 10, max: 50 }, "LTE", 50, "YES"],
    [{ min: 50, max: 51 }, "LTE", 50, "UNKNOWN"],
    [{ min: 51, max: 249 }, "LTE", 50, "NO"],
    [{ min: 50, max: 50 }, "EQ", 50, "YES"],
    [{ min: 50, max: 249 }, "EQ", 50, "UNKNOWN"],
    [{ min: 51, max: 249 }, "EQ", 50, "NO"],
    [{ min: 51, max: 249 }, "NEQ", 50, "YES"],
    [{ min: 50, max: 249 }, "NEQ", 50, "UNKNOWN"],
    [{ min: 50, max: 50 }, "NEQ", 50, "NO"],
    // A missing bound is open.
    [{ min: 250 }, "GTE", 50, "YES"],
    [{ min: 10 }, "GTE", 50, "UNKNOWN"],
    [{ min: 10 }, "LT", 50, "UNKNOWN"],
    [{ max: 49 }, "GTE", 50, "NO"],
    [{ max: 249 }, "GTE", 50, "UNKNOWN"],
    // Every company has at least one person.
    [{ max: 249 }, "GTE", 1, "YES"],
  ])("compares the company size %o with %s %i: %s", (companySize, operator, value, result) => {
    const criterion: Criterion = { attribute: "companySize", operator, value };

    expect(checkCriterion(criterion, { companySize })).toBe(result);
  });

  test("doesn't know a missing company size", () => {
    const criterion: Criterion = { attribute: "companySize", operator: "GTE", value: 50 };

    expect(checkCriterion(criterion, {})).toBe("UNKNOWN");
  });
});

test.each<[CriterionResult[], boolean, Match]>([
  [["YES", "YES"], true, "YES"],
  [["YES", "UNKNOWN"], true, "POSSIBLY"],
  [["UNKNOWN", "NO"], true, "NO"],
  [["YES", "NO"], true, "NO"],
  [["YES"], false, "POSSIBLY"],
  [["UNKNOWN"], false, "POSSIBLY"],
  [["NO"], false, "NO"],
])("matches an Effect whose Criteria give %o, fully mapped %s: %s", (results, isMapped, match) => {
  expect(matchEffect(results, isMapped)).toBe(match);
});
