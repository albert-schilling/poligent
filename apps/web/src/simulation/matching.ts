import type { CompanySize, Profile } from "#/profile/profile.ts";
import type { Criterion, CriterionResult, Match } from "#/procedures/procedure.ts";

/** The results of a Match, best first. */
const MATCHES: readonly Match[] = ["YES", "POSSIBLY", "NO"];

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

/** Returns whether the Profile belongs to an Affected group, given the results of its Criteria. */
export function matchGroup(results: CriterionResult[]): Match {
  if (results.includes("NO")) return "NO";

  return results.includes("UNKNOWN") ? "POSSIBLY" : "YES";
}

/** Returns the Match of an Effect. One that isn't fully mapped gives at most `POSSIBLY`. */
export function matchEffect(results: CriterionResult[], isFullyMapped: boolean): Match {
  const match = matchGroup(results);

  return match === "YES" && !isFullyMapped ? "POSSIBLY" : match;
}

/** Returns the best of several Matches, `NO` when there are none. */
export function bestMatch(matches: Match[]): Match {
  return MATCHES.find((match) => matches.includes(match)) ?? "NO";
}

/** Returns `UNKNOWN` when only a part of the range meets the Criterion. */
function checkCompanySize(
  { operator, value }: Extract<Criterion, { attribute: "companySize" }>,
  { min = 1, max = Infinity }: CompanySize,
): CriterionResult {
  switch (operator) {
    case "GTE":
      return checkRange(min >= value, max < value);
    case "GT":
      return checkRange(min > value, max <= value);
    case "LTE":
      return checkRange(max <= value, min > value);
    case "LT":
      return checkRange(max < value, min >= value);
    case "EQ":
      return checkRange(min === value && max === value, max < value || min > value);
    case "NEQ":
      return checkRange(max < value || min > value, min === value && max === value);
  }
}

/** Combines whether every size in the range meets a Criterion, and whether none does. */
function checkRange(all: boolean, none: boolean): CriterionResult {
  return all || none ? toResult(all) : "UNKNOWN";
}

/** Returns the result of a Criterion whose answer is known. */
function toResult(isMet: boolean): CriterionResult {
  return isMet ? "YES" : "NO";
}
