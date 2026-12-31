import { z } from "zod";

/** Checks one way a person works. */
const employmentSchema = z.enum([
  "EMPLOYEE",
  "INTERN",
  "CIVIL_SERVANT",
  "SELF_EMPLOYED",
  "EMPLOYER",
]);

/** Checks a stage of education. */
const educationSchema = z.enum(["NONE", "PUPIL", "APPRENTICE", "DUAL_STUDENT", "STUDENT"]);

/** Checks one bound of a company size. */
const staffCountSchema = z.int().positive();

/** Checks a company size: at least one bound, and `min` not above `max`. */
export const companySizeSchema = z
  .object({ min: staffCountSchema.exactOptional(), max: staffCountSchema.exactOptional() })
  .refine(({ min, max }) => min !== undefined || max !== undefined)
  .refine(({ min = 1, max = Infinity }) => min <= max);

/**
 * Checks a Profile. Every attribute may be missing, which means unknown.
 * A change that breaks stored Profiles needs a step in `profile-migrations.ts`.
 */
export const profileSchema = z.object({
  employment: z
    .array(employmentSchema)
    .min(1)
    .refine((values) => new Set(values).size === values.length)
    .exactOptional(),
  education: educationSchema.exactOptional(),
  companySize: companySizeSchema.exactOptional(),
  publicSector: z.boolean().exactOptional(),
  jobSeeking: z.boolean().exactOptional(),
  retired: z.boolean().exactOptional(),
  caringForRelatives: z.boolean().exactOptional(),
});

/** One way a person works. */
export type Employment = z.infer<typeof employmentSchema>;

/** The stage of education a person is in. `NONE` is an answer, unlike a missing value. */
export type Education = z.infer<typeof educationSchema>;

/** The employer's staff count as a range. A missing bound is open, an exact count has two equal bounds. */
export type CompanySize = z.infer<typeof companySizeSchema>;

/** The facts about a person that we use to judge relevance. A missing value means unknown. */
export type Profile = z.infer<typeof profileSchema>;

/** The name of a Profile attribute. */
export type ProfileAttribute = keyof Profile;

/** New values for some Profile attributes. `undefined` or an empty list makes one unknown again. */
export type ProfileChanges = {
  [Attribute in ProfileAttribute]?: Profile[Attribute] | undefined;
};

/** Returns the Profile with the changes applied. Throws when a new value is invalid. */
export function changeProfile(profile: Profile, changes: ProfileChanges): Profile {
  const known = Object.entries({ ...profile, ...changes }).filter(
    ([, value]) => value !== undefined && !(Array.isArray(value) && value.length === 0),
  );
  const result = profileSchema.safeParse(Object.fromEntries(known));

  // The error names no attribute or value, because errors end up in logs.
  if (!result.success) throw new Error("The Profile change has an invalid value");

  return result.data;
}
