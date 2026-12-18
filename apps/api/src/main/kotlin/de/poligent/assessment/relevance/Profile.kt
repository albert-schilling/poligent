package de.poligent.assessment.relevance

/**
 * The facts about a person that a question comes with. Null or empty means unknown.
 * The attributes are those of docs/research/profile-matching.md.
 */
data class Profile(
    val employment: Set<Employment> = emptySet(),
    val education: Education? = null,
    val jobSeeking: Boolean? = null,
    val retired: Boolean? = null,
    val workingTime: WorkingTime? = null,
    val fixedTerm: Boolean? = null,
    val parent: Boolean? = null,
    val caringForRelatives: Boolean? = null,
    val shiftWork: Boolean? = null,
    val companySize: CompanySize? = null,
    val birthYear: Int? = null,
)

enum class Employment { EMPLOYEE, INTERN, CIVIL_SERVANT, SELF_EMPLOYED, EMPLOYER }

enum class Education { NONE, PUPIL, APPRENTICE, DUAL_STUDENT, STUDENT }

enum class WorkingTime { FULL_TIME, PART_TIME, MINI_JOB }

/** The employer's staff count as a range. A missing bound is open. */
data class CompanySize(val min: Int? = null, val max: Int? = null)
