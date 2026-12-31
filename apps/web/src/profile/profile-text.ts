import type { CompanySize, Education, Employment, Profile, ProfileAttribute } from "./profile.ts";

/** The Profile attributes that are answered with yes or no. */
type YesNoAttribute = Exclude<ProfileAttribute, "employment" | "education" | "companySize">;

/** The wording for a Profile in one language. */
export type ProfileWording = {
  employment: Record<Employment, string>;
  education: Record<Education, string>;
  companySize: (size: CompanySize) => string;
  yes: string;
  no: string;
  unknown: string;
  /** What the summary says when the answer is yes, such as "Retired". */
  summary: Record<YesNoAttribute, string>;
};

/** Returns the Profile in one line, such as "Employee · 300 staff". It leaves out "no", "none" and unknown. */
export function summarizeProfile(profile: Profile, wording: ProfileWording): string {
  const { employment, education, companySize } = profile;

  return [
    employment && describeEmployment(employment, wording),
    education && education !== "NONE" && wording.education[education],
    companySize && wording.companySize(companySize),
    profile.publicSector && wording.summary.publicSector,
    profile.jobSeeking && wording.summary.jobSeeking,
    profile.retired && wording.summary.retired,
    profile.caringForRelatives && wording.summary.caringForRelatives,
  ]
    .filter(Boolean)
    .join(" · ");
}

/** Returns the answer the Profile holds for one attribute. */
export function describeAnswer(
  profile: Profile,
  attribute: ProfileAttribute,
  wording: ProfileWording,
): string {
  if (profile[attribute] === undefined) return wording.unknown;

  switch (attribute) {
    case "employment":
      return describeEmployment(profile[attribute], wording);
    case "education":
      return wording.education[profile[attribute]];
    case "companySize":
      return wording.companySize(profile[attribute]);
    default:
      return profile[attribute] ? wording.yes : wording.no;
  }
}

/** Lists the ways a person works, such as "Employee, Intern". */
function describeEmployment(employment: Employment[], wording: ProfileWording): string {
  return employment.map((value) => wording.employment[value]).join(", ");
}
