import type { CompanySize, Profile } from "#/profile/profile.ts";
import type { Criterion, CriterionResult, Match } from "#/procedures/procedure.ts";

/** A Criterion on the company size. */
type CompanySizeCriterion = Extract<Criterion, { attribute: "companySize" }>;

/** Whether one company size meets a Criterion, by its operator. */
const COMPARISONS: Record<
  CompanySizeCriterion["operator"],
  (size: number, value: number) => boolean
> = {
  EQ: (size, value) => size === value,
  NEQ: (size, value) => size !== value,
  GT: (size, value) => size > value,
  GTE: (size, value) => size >= value,
  LT: (size, value) => size < value,
  LTE: (size, value) => size <= value,
};

/** Compares a Profile with one Criterion (docs/adr/0008-normalized-affected-groups.md). */
export function checkCriterion(criterion: Criterion, profile: Profile): CriterionResult {
  switch (criterion.attribute) {
    case "employment": {
      const values = profile.employment;
      if (!values) return "UNKNOWN";

      return toResult(values.includes(criterion.value) === (criterion.operator === "CONTAINS"));
    }
    case "companySize":
      return profile.companySize ? checkCompanySize(criterion, profile.companySize) : "UNKNOWN";
    default: {
      const value = profile[criterion.attribute];
      if (value === undefined) return "UNKNOWN";

      return toResult((value === criterion.value) === (criterion.operator === "EQ"));
    }
  }
}

/**
 * Returns whether the Profile belongs to an Effect's Affected group, given the results of its
 * Criteria. An Effect that isn't fully mapped gives at most `POSSIBLY`.
 */
export function matchEffect(results: CriterionResult[], isFullyMapped: boolean): Match {
  if (results.includes("NO")) return "NO";

  return results.includes("UNKNOWN") || !isFullyMapped ? "POSSIBLY" : "YES";
}

/** Returns `UNKNOWN` when only a part of the range meets the Criterion. */
function checkCompanySize(
  { operator, value }: CompanySizeCriterion,
  { min = 1, max = Infinity }: CompanySize,
): CriterionResult {
  // The result can only change at the Criterion's value, so the ends and the size closest to it suffice.
  const closest = Math.min(Math.max(value, min), max);
  const results = [min, closest, max].map((size) => COMPARISONS[operator](size, value));

  return new Set(results).size === 1 ? toResult(results.includes(true)) : "UNKNOWN";
}

/** Returns the result of a Criterion whose answer is known. */
function toResult(isMet: boolean): CriterionResult {
  return isMet ? "YES" : "NO";
}
