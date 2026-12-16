package de.poligent.legislation

/** Where a Procedure stands, in our own small classification. See the glossary. */
enum class LegislativeState {
    /** A Bill exists, but Parliament hasn't referred it to a committee yet. */
    INTRODUCED,

    /** Parliament's committees or the mediation committee work on it. */
    IN_DELIBERATION,

    /** The Committee recommendation is published; Parliament's final vote is pending. */
    DECISION_READY,

    /** Parliament has passed it, but it isn't promulgated yet. */
    PASSED,

    /** The law has been promulgated. */
    ENACTED,

    /** Merged into another Procedure, which decides the outcome. */
    MERGED,

    /** Ended without promulgation: rejected, withdrawn, refused or lapsed. */
    FAILED,

    /** We couldn't classify the source's status. */
    UNKNOWN,
}
