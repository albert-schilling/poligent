package de.poligent.legislation

import java.time.LocalDate
import java.time.OffsetDateTime

/** A Procedure as a source describes it, translated into our terms by `ingestion`. */
data class SourceProcedure(
    // The source's record
    val source: Source,
    val sourceId: String,
    /** The source's own status, for DIP the DIP status. */
    val sourceStatus: String?,
    val sourceUpdatedAt: OffsetDateTime,
    // What it is about
    val electoralTerm: Int,
    val title: String,
    val abstract: String?,
    /** Who introduced the bill, as the source names them, for example "Bundesregierung". */
    val initiators: List<String>,
    // Its outcome
    /** Null if the source doesn't say. */
    val requiresConsent: Boolean?,
    val promulgatedOn: LocalDate?,
    val promulgationCitation: String?,
    val entriesIntoForce: List<EntryIntoForce>,
    // Why we track it, and its history
    val includedBy: IncludedBy,
    val steps: List<SourceStep>,
)

data class EntryIntoForce(val appliesFrom: LocalDate, val explanation: String?)

data class SourceStep(
    val sourceId: String,
    val sourceUpdatedAt: OffsetDateTime,
    val title: String,
    val chamber: Chamber,
    val occurredOn: LocalDate,
    /** Null if the step refers to something we don't store, such as a plenary protocol. */
    val printedPaper: SourcePrintedPaper?,
)

data class SourcePrintedPaper(
    val sourceId: String,
    /** The source's own document type, for example "Gesetzentwurf". */
    val sourceType: String?,
    val documentType: DocumentType,
    val documentNumber: String,
    val chamber: Chamber,
    val publishedOn: LocalDate,
    val pdfUrl: String?,
)

enum class Source { DIP }

enum class Chamber { PARLIAMENT, FEDERAL_COUNCIL }

enum class DocumentType { BILL, COMMITTEE_RECOMMENDATION, AMENDMENT, STATEMENT, DECISION, OTHER }

/** Why we track a Procedure. */
enum class IncludedBy {
    /** The source's tags matched the Scope rule. */
    RULE,

    /** Only the Scope classifier included it. */
    CLASSIFIER,

    /** The scope rules file includes it by hand. */
    MANUAL,
}
