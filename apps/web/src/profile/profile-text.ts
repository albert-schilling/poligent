import type { TFunction } from "i18next";
import { capitalize } from "#/i18n/capitalize.ts";
import { enumKey } from "#/i18n/enum-key.ts";
import type { Language } from "#/i18n/language.ts";
import type { CompanySize, Employment, Profile, ProfileAttribute } from "./profile.ts";

/** Returns the text for a key of the `profile` namespace, in the current language. */
type ProfileTexts = TFunction<"profile">;

/** Returns the Profile in one line, such as "Employee · 300 staff". It leaves out "no", "none" and unknown. */
export function summarizeProfile(profile: Profile, t: ProfileTexts, language: Language): string {
  const { employment, education, companySize } = profile;

  return [
    employment && describeEmployment(employment, t),
    education && education !== "NONE" && t(`education.${enumKey(education)}`),
    companySize && describeCompanySize(companySize, t),
    profile.publicSector && t("public_sector"),
    profile.jobSeeking && t("job_seeking"),
    profile.retired && t("retired"),
    profile.caringForRelatives && t("caring_for_relatives"),
  ]
    .filter((part) => typeof part === "string")
    .map((part) => capitalize(part, language))
    .join(" · ");
}

/** Returns the answer the Profile holds for one attribute, such as "Employee" or "Unknown". */
export function describeAnswer(
  profile: Profile,
  attribute: ProfileAttribute,
  t: ProfileTexts,
  language: Language,
): string {
  return capitalize(findAnswer(profile, attribute, t), language);
}

/** Returns the answer as it reads in the middle of a sentence. */
function findAnswer(profile: Profile, attribute: ProfileAttribute, t: ProfileTexts): string {
  if (profile[attribute] === undefined) return t("unknown");

  switch (attribute) {
    case "employment":
      return describeEmployment(profile[attribute], t);
    case "education":
      return t(`education.${enumKey(profile[attribute])}`);
    case "companySize":
      return describeCompanySize(profile[attribute], t);
    default:
      return profile[attribute] ? t("yes") : t("no");
  }
}

/** Lists the ways a person works, such as "employee, intern". */
function describeEmployment(employment: Employment[], t: ProfileTexts): string {
  return employment.map((value) => t(`employment.${enumKey(value)}`)).join(", ");
}

/** Describes the staff count, such as "300 staff" or "10–49 staff". At least one bound is known. */
function describeCompanySize({ min, max }: CompanySize, t: ProfileTexts): string {
  if (min === undefined) return t("staff_count_or_fewer", { max });
  if (max === undefined) return t("staff_count_or_more", { min });
  if (min === max) return t("staff_count", { count: min });

  return t("staff_count_range", { min, max });
}
