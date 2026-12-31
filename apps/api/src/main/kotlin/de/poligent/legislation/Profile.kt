package de.poligent.legislation

/**
 * The facts about a person that a question comes with. Null or empty means unknown.
 * Each nested class is a category of Profile attributes, and each of its properties is one
 * attribute. `profileAttributes` derives the attribute list from them, so names must be unique
 * across categories. The reasons for each attribute are in docs/research/profile-matching.md.
 */
data class Profile(
    val base: Base = Base(),
    val work: Work = Work(),
    val education: Education = Education(),
    val family: Family = Family(),
) {
    data class Base(val birthYear: Int? = null, val retired: Boolean? = null)

    data class Work(
        val employment: Set<Employment> = emptySet(),
        val jobSeeking: Boolean? = null,
        @param:DependsOn("employment") val workingTime: WorkingTime? = null,
        @param:DependsOn("employment") val fixedTerm: Boolean? = null,
        @param:DependsOn("employment") val shiftWork: Boolean? = null,
        @param:DependsOn("employment") val companySize: CompanySize? = null,
    )

    data class Education(val education: EducationStage? = null)

    data class Family(val parent: Boolean? = null, val caringForRelatives: Boolean? = null)
}

/** The attribute only makes sense once the Profile has a value for [attribute]. */
@Target(AnnotationTarget.VALUE_PARAMETER)
annotation class DependsOn(val attribute: String)

enum class Employment { EMPLOYEE, INTERN, CIVIL_SERVANT, SELF_EMPLOYED, EMPLOYER }

enum class EducationStage { NONE, PUPIL, APPRENTICE, DUAL_STUDENT, STUDENT }

enum class WorkingTime { FULL_TIME, PART_TIME, MINI_JOB }

/**
 * The staff count as a range: of the employer, or of an employer's own company. A missing bound is
 * open.
 */
data class CompanySize(val min: Int? = null, val max: Int? = null)
