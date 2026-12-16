package de.poligent.legislation.procedure

import de.poligent.legislation.EntryIntoForce
import de.poligent.legislation.LegislativeState
import de.poligent.legislation.Source
import de.poligent.legislation.SourcePrintedPaper
import de.poligent.legislation.SourceProcedure
import de.poligent.legislation.SourceStep
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.util.UUID

/**
 * Writes Procedures with plain SQL (ADR 0009). Only SQL here: the rules live in [ProcedureService].
 * Each upsert inserts a new record or updates a known one, and returns our ID either way.
 */
@Repository
class ProcedureRepository(private val jdbc: JdbcClient) {
    fun upsertProcedure(procedure: SourceProcedure, legislativeState: LegislativeState, isStruckDown: Boolean): UUID =
        jdbc
            .sql(
                """
                insert into procedures (
                    source, source_id, source_status, source_updated_at,
                    electoral_term, title, abstract, initiators,
                    legislative_state, requires_consent, promulgated_on, promulgation_citation, is_struck_down,
                    included_by
                )
                values (
                    :source, :sourceId, :sourceStatus, :sourceUpdatedAt,
                    :electoralTerm, :title, :abstract, :initiators,
                    :legislativeState, :requiresConsent, :promulgatedOn, :promulgationCitation, :isStruckDown,
                    :includedBy
                )
                on conflict (source, source_id) do update set
                    source_status = excluded.source_status,
                    source_updated_at = excluded.source_updated_at,

                    electoral_term = excluded.electoral_term,
                    title = excluded.title,
                    abstract = excluded.abstract,
                    initiators = excluded.initiators,

                    legislative_state = excluded.legislative_state,
                    requires_consent = excluded.requires_consent,
                    promulgated_on = excluded.promulgated_on,
                    promulgation_citation = excluded.promulgation_citation,
                    is_struck_down = excluded.is_struck_down,

                    included_by = excluded.included_by
                returning id
                """,
            ).params(
                mapOf(
                    "source" to procedure.source.name,
                    "sourceId" to procedure.sourceId,
                    "sourceStatus" to procedure.sourceStatus,
                    "sourceUpdatedAt" to procedure.sourceUpdatedAt,
                    "electoralTerm" to procedure.electoralTerm,
                    "title" to procedure.title,
                    "abstract" to procedure.abstract,
                    // An array binds as one Postgres array. A list would expand into one parameter per element.
                    "initiators" to procedure.initiators.toTypedArray(),
                    "legislativeState" to legislativeState.name,
                    "requiresConsent" to procedure.requiresConsent,
                    "promulgatedOn" to procedure.promulgatedOn,
                    "promulgationCitation" to procedure.promulgationCitation,
                    "isStruckDown" to isStruckDown,
                    "includedBy" to procedure.includedBy.name,
                ),
            ).query(UUID::class.java)
            .single()

    /** A source only lists the current dates, so the old ones go. */
    fun replaceEntriesIntoForce(procedureId: UUID, entries: List<EntryIntoForce>) {
        jdbc
            .sql("delete from entries_into_force where procedure_id = :procedureId")
            .param("procedureId", procedureId)
            .update()

        for (entry in entries) {
            jdbc
                .sql(
                    """
                    insert into entries_into_force (procedure_id, applies_from, explanation)
                    values (:procedureId, :appliesFrom, :explanation)
                    """,
                ).params(
                    mapOf(
                        "procedureId" to procedureId,
                        "appliesFrom" to entry.appliesFrom,
                        "explanation" to entry.explanation,
                    ),
                ).update()
        }
    }

    fun upsertPrintedPaper(source: Source, paper: SourcePrintedPaper, isKeyDocument: Boolean): UUID = jdbc
        .sql(
            """
                insert into printed_papers (
                    source, source_id, source_type,
                    document_type, document_number, chamber, published_on, pdf_url, is_key_document
                )
                values (
                    :source, :sourceId, :sourceType,
                    :documentType, :documentNumber, :chamber, :publishedOn, :pdfUrl, :isKeyDocument
                )
                on conflict (source, source_id) do update set
                    source_type = excluded.source_type,

                    document_type = excluded.document_type,
                    document_number = excluded.document_number,
                    chamber = excluded.chamber,
                    published_on = excluded.published_on,
                    pdf_url = excluded.pdf_url,
                    is_key_document = excluded.is_key_document
                returning id
                """,
        ).params(
            mapOf(
                "source" to source.name,
                "sourceId" to paper.sourceId,
                "sourceType" to paper.sourceType,
                "documentType" to paper.documentType.name,
                "documentNumber" to paper.documentNumber,
                "chamber" to paper.chamber.name,
                "publishedOn" to paper.publishedOn,
                "pdfUrl" to paper.pdfUrl,
                "isKeyDocument" to isKeyDocument,
            ),
        ).query(UUID::class.java)
        .single()

    /** The update leaves out `first_ingested_at`, so a known step keeps the time we first saw it. */
    fun upsertStep(source: Source, procedureId: UUID, step: SourceStep, printedPaperId: UUID?) {
        jdbc
            .sql(
                """
                insert into procedure_steps (
                    source, source_id, source_updated_at,
                    procedure_id, title, chamber, occurred_on, printed_paper_id
                )
                values (
                    :source, :sourceId, :sourceUpdatedAt,
                    :procedureId, :title, :chamber, :occurredOn, :printedPaperId
                )
                on conflict (source, source_id) do update set
                    source_updated_at = excluded.source_updated_at,

                    procedure_id = excluded.procedure_id,
                    title = excluded.title,
                    chamber = excluded.chamber,
                    occurred_on = excluded.occurred_on,
                    printed_paper_id = excluded.printed_paper_id
                """,
            ).params(
                mapOf(
                    "source" to source.name,
                    "sourceId" to step.sourceId,
                    "sourceUpdatedAt" to step.sourceUpdatedAt,
                    "procedureId" to procedureId,
                    "title" to step.title,
                    "chamber" to step.chamber.name,
                    "occurredOn" to step.occurredOn,
                    "printedPaperId" to printedPaperId,
                ),
            ).update()
    }
}
