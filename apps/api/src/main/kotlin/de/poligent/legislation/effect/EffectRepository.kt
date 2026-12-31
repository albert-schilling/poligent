package de.poligent.legislation.effect

import org.springframework.jdbc.core.RowCallbackHandler
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.util.UUID

/**
 * Reads the Key documents to extract, and writes Effects and Affected groups with plain SQL
 * (ADR 0009). Only SQL here: the rules live in [EffectExtractionService].
 */
@Repository
class EffectRepository(private val jdbc: JdbcClient) {
    /**
     * Makes other transactions that call this wait until this one ends. Without it, one could
     * delete an unused group that another one is about to use.
     */
    fun lockEffects() {
        jdbc
            .sql("select pg_advisory_xact_lock(hashtext('procedure_effects'))")
            .query(RowCallbackHandler { })
    }

    /** Copies an extracted document's Effects to the Procedures that cite it but have none of it. */
    fun copyEffectsToNewProcedures() {
        jdbc
            .sql(
                """
                insert into procedure_effects (
                    procedure_id, printed_paper_id, affected_group_id,
                    addressee_quote, effect, impact_level, is_fully_mapped, cited_passage,
                    model, prompt_version, attributes_version
                )
                select distinct
                    s.procedure_id, e.printed_paper_id, e.affected_group_id,
                    e.addressee_quote, e.effect, e.impact_level, e.is_fully_mapped, e.cited_passage,
                    e.model, e.prompt_version, e.attributes_version
                from procedure_effects e
                join printed_papers p on p.id = e.printed_paper_id
                join procedure_steps s on s.printed_paper_id = p.id
                where p.is_key_document and p.effects_extracted_at is not null
                    and not exists (
                        select from procedure_effects own
                        where own.printed_paper_id = p.id and own.procedure_id = s.procedure_id
                    )
                """,
            ).update()
    }

    /**
     * Deletes Effects whose Procedure doesn't cite the document anymore, or whose document isn't a
     * Key document anymore. A document that loses all its Effects this way counts as not
     * extracted, so it is extracted again if it comes back.
     */
    fun deleteOutdatedEffects() {
        jdbc
            .sql(
                """
                delete from procedure_effects e
                using printed_papers p
                where p.id = e.printed_paper_id and (
                    not p.is_key_document
                    or not exists (
                        select from procedure_steps s
                        where s.printed_paper_id = p.id and s.procedure_id = e.procedure_id
                    )
                )
                """,
            ).update()
        jdbc
            .sql(
                """
                update printed_papers p set effects_extracted_at = null
                where effects_extracted_at is not null and (
                    not is_key_document
                    or not exists (select from procedure_steps s where s.printed_paper_id = p.id)
                )
                """,
            ).update()
    }

    /** Key documents with a text that a Procedure cites and that weren't extracted yet. */
    fun keyDocumentsToExtract(): List<UUID> = jdbc
        .sql(
            """
            select id
            from printed_papers p
            where is_key_document and full_text is not null and effects_extracted_at is null
                and exists (select from procedure_steps s where s.printed_paper_id = p.id)
            order by document_number
            """,
        ).query(UUID::class.java)
        .list()
        .filterNotNull()

    fun keyDocument(id: UUID): KeyDocument = jdbc
        .sql(
            """
            select
                p.document_number,
                p.full_text,
                (
                    select string_agg(title, '; ' order by title) from procedures
                    where id in (
                        select procedure_id from procedure_steps where printed_paper_id = p.id
                    )
                ) as procedure_titles
            from printed_papers p
            where p.id = :id
            """,
        ).param("id", id)
        .query { rs, _ ->
            KeyDocument(
                documentNumber = rs.getString("document_number"),
                text = rs.getString("full_text"),
                procedureTitles = rs.getString("procedure_titles"),
            )
        }.single()

    /**
     * Marks the document as extracted and removes its old Effects. Does nothing and returns false
     * if its text isn't [text] anymore.
     */
    fun startExtraction(printedPaperId: UUID, text: String): Boolean {
        val marked = jdbc
            .sql(
                """
                update printed_papers set effects_extracted_at = now()
                where id = :id and full_text = :text
                """,
            ).params(mapOf("id" to printedPaperId, "text" to text))
            .update()
        if (marked == 0) return false

        jdbc
            .sql("delete from procedure_effects where printed_paper_id = :printedPaperId")
            .param("printedPaperId", printedPaperId)
            .update()
        return true
    }

    /** Returns the ID of the one Affected group with these Criteria, and creates it if needed. */
    fun findOrCreateGroup(criteria: Set<Criterion>): UUID {
        val rows = criteria.map { criterion ->
            val isAge = criterion.attribute == AGE
            CriterionRow(
                attributeId = attributeId(if (isAge) BIRTH_YEAR else criterion.attribute),
                isAge = isAge,
                criterion = criterion,
            )
        }

        val groupId = jdbc
            .sql(
                // The update changes nothing, but makes Postgres return a known group's ID too.
                """
                insert into affected_groups (criteria_key) values (:criteriaKey)
                on conflict (criteria_key) do update set criteria_key = excluded.criteria_key
                returning id
                """,
            ).param("criteriaKey", rows.map { it.key }.sorted().joinToString("\n"))
            .query(UUID::class.java)
            .single()

        for (row in rows) {
            jdbc
                .sql(
                    """
                    insert into affected_group_criteria (
                        affected_group_id, profile_attribute_id, is_age, operator, value
                    )
                    values (:groupId, :attributeId, :isAge, :operator, :value)
                    on conflict do nothing
                    """,
                ).params(
                    mapOf(
                        "groupId" to groupId,
                        "attributeId" to row.attributeId,
                        "isAge" to row.isAge,
                        "operator" to row.criterion.operator.name,
                        "value" to row.criterion.value,
                    ),
                ).update()
        }
        return groupId
    }

    /** Saves the Effect for each Procedure that cites the document. */
    fun insertEffect(
        printedPaperId: UUID,
        groupId: UUID,
        effect: Effect,
        origin: ExtractionOrigin,
    ) {
        jdbc
            .sql(
                """
                insert into procedure_effects (
                    procedure_id, printed_paper_id, affected_group_id,
                    addressee_quote, effect, impact_level, is_fully_mapped, cited_passage,
                    model, prompt_version, attributes_version
                )
                select distinct
                    procedure_id, printed_paper_id, cast(:groupId as uuid),
                    :addresseeQuote, :effect, :impactLevel, :isFullyMapped, :citedPassage,
                    :model, :promptVersion, :attributesVersion
                from procedure_steps
                where printed_paper_id = :printedPaperId
                """,
            ).params(
                mapOf(
                    "printedPaperId" to printedPaperId,
                    "groupId" to groupId,
                    "addresseeQuote" to effect.addresseeQuote,
                    "effect" to effect.effect,
                    "impactLevel" to effect.impactLevel.name,
                    "isFullyMapped" to effect.isFullyMapped,
                    "citedPassage" to effect.citedPassage,
                    "model" to origin.model,
                    "promptVersion" to origin.promptVersion,
                    "attributesVersion" to origin.attributesVersion,
                ),
            ).update()
    }

    fun deleteUnusedGroups() {
        jdbc
            .sql(
                """
                delete from affected_groups g
                where not exists (
                    select from procedure_effects e where e.affected_group_id = g.id
                )
                """,
            ).update()
    }

    private fun attributeId(name: String): UUID = jdbc
        .sql("select id from profile_attributes where name = :name")
        .param("name", name)
        .query(UUID::class.java)
        .single()
}

/** A Key document to extract Effects from. */
data class KeyDocument(
    val documentNumber: String,
    val text: String,
    /** The titles of the Procedures that cite it. Usually one. */
    val procedureTitles: String,
)

/** What produced an Effect. */
data class ExtractionOrigin(
    val model: String,
    val promptVersion: String,
    val attributesVersion: String,
)

private class CriterionRow(val attributeId: UUID, val isAge: Boolean, val criterion: Criterion) {
    /** Uses the attribute's ID, so renaming an attribute keeps the key. */
    val key = listOfNotNull(
        attributeId,
        AGE.takeIf { isAge },
        criterion.operator,
        criterion.value,
    ).joinToString(" ")
}
