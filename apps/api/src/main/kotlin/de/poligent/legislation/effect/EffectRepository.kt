package de.poligent.legislation.effect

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
     * Key documents with a text that weren't extracted yet. Also those a Procedure started to cite
     * after the extraction, so it has none of their Effects.
     */
    fun keyDocumentsToExtract(): List<UUID> = jdbc
        .sql(
            """
            select p.id
            from printed_papers p
            join procedure_steps s on s.printed_paper_id = p.id
            left join procedure_effects e
                on e.printed_paper_id = p.id and e.procedure_id = s.procedure_id
            where p.is_key_document and p.full_text is not null
            group by p.id
            having p.effects_extracted_at is null
                or (count(e.id) > 0 and count(*) filter (where e.id is null) > 0)
            order by p.document_number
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
                id = id,
                documentNumber = rs.getString("document_number"),
                text = rs.getString("full_text"),
                procedureTitles = rs.getString("procedure_titles"),
            )
        }.single()

    /** Removes the document's Effects and marks it as extracted. */
    fun startExtraction(printedPaperId: UUID) {
        jdbc
            .sql("delete from procedure_effects where printed_paper_id = :printedPaperId")
            .param("printedPaperId", printedPaperId)
            .update()
        jdbc
            .sql("update printed_papers set effects_extracted_at = now() where id = :id")
            .param("id", printedPaperId)
            .update()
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
    val id: UUID,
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
