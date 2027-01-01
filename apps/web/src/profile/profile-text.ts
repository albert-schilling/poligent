import type { TFunction } from "i18next";
import { CAPITALIZE } from "#/i18n/capitalize.ts";
import { toLowerCase } from "#/lib/to-lower-case.ts";
import type { CompanySize, Employment, Profile, ProfileAttribute } from "./profile.ts";

/** Returns the text for a key of the `profile` namespace, in the current language. */
type ProfileTexts = TFunction<"profile">;

/** Returns the Profile in one line, such as "Employee · 300 staff". It leaves out "no", "none" and unknown. */
export function summarizeProfile(profile: Profile, t: ProfileTexts): string {
  const { employment, education, companySize } = profile;

  return [
    employment && describeEmployment(employment, t),
    education &&
      education !== "NONE" &&
      t(`education.${toLowerCase(education)}`, { postProcess: CAPITALIZE }),
    companySize && describeCompanySize(companySize, t),
    profile.publicSector && t("public_sector", { postProcess: CAPITALIZE }),
    profile.jobSeeking && t("job_seeking", { postProcess: CAPITALIZE }),
    profile.retired && t("retired", { postProcess: CAPITALIZE }),
    profile.caringForRelatives && t("caring_for_relatives", { postProcess: CAPITALIZE }),
  ]
    .filter(Boolean)
    .join(" · ");
}

/** Returns the answer the Profile holds for one attribute, such as "Employee" or "Unknown". */
export function describeAnswer(
  profile: Profile,
  attribute: ProfileAttribute,
  t: ProfileTexts,
): string {
  if (profile[attribute] === undefined) return t("unknown", { postProcess: CAPITALIZE });

  switch (attribute) {
    case "employment":
      return describeEmployment(profile[attribute], t);
    case "education":
      return t(`education.${toLowerCase(profile[attribute])}`, { postProcess: CAPITALIZE });
    case "companySize":
      return describeCompanySize(profile[attribute], t);
    default:
      return t(profile[attribute] ? "yes" : "no", { postProcess: CAPITALIZE });
  }
}

/** Lists the ways a person works, such as "Employee, intern". */
function describeEmployment(employment: Employment[], t: ProfileTexts): string {
  return employment
    .map((value, index) =>
      t(`employment.${toLowerCase(value)}`, { postProcess: index === 0 ? CAPITALIZE : [] }),
    )
    .join(", ");
}

/** Describes the staff count, such as "300 staff" or "10–49 staff". At least one bound is known. */
function describeCompanySize({ min, max }: CompanySize, t: ProfileTexts): string {
  if (min === undefined) return t("staff_count_or_fewer", { max });
  if (max === undefined) return t("staff_count_or_more", { min });
  if (min === max) return t("staff_count", { count: min });

  return t("staff_count_range", { min, max });
}
