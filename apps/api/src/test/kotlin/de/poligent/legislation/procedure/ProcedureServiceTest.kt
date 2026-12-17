package de.poligent.legislation.procedure

import de.poligent.TestcontainersConfiguration
import de.poligent.legislation.Chamber
import de.poligent.legislation.Chamber.FEDERAL_COUNCIL
import de.poligent.legislation.Chamber.PARLIAMENT
import de.poligent.legislation.DocumentType.BILL
import de.poligent.legislation.EntryIntoForce
import de.poligent.legislation.IncludedBy
import de.poligent.legislation.LegislationApi
import de.poligent.legislation.Source
import de.poligent.legislation.SourcePrintedPaper
import de.poligent.legislation.SourceProcedure
import de.poligent.legislation.SourceStep
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlin.test.assertEquals

// Each test runs in a transaction that is rolled back, so tests don't see each other's rows.
@SpringBootTest
@Import(TestcontainersConfiguration::class)
@Transactional
class ProcedureServiceTest(private val legislation: LegislationApi, private val jdbc: JdbcClient) {
    @Test
    fun `saves a Procedure with its steps, Printed papers and entries into force`() {
        legislation.save(procedure)

        assertEquals(
            listOf("ENACTED", "false", "{Bundesregierung}"),
            row("select legislative_state, is_struck_down::text, initiators from procedures"),
        )
        assertEquals(2L, count("procedure_steps"))
        assertEquals(1L, count("entries_into_force"))

        // Only Parliament's Bill is a Key document, not the Federal Council's copy.
        assertEquals(
            listOf("21/3207 true", "553/25 false"),
            jdbc
                .sql(
                    """
                    select document_number || ' ' || is_key_document from printed_papers
                    order by document_number
                    """,
                )
                .query(String::class.java)
                .list(),
        )
    }

    @Test
    fun `saving again updates the rows and keeps when a step was first stored`() {
        legislation.save(procedure)
        jdbc.sql("update procedure_steps set first_ingested_at = '2026-01-01T00:00:00Z'").update()

        legislation.save(
            procedure.copy(
                title = "New title",
                entriesIntoForce = listOf(EntryIntoForce(LocalDate.of(2026, 11, 1), "Art. 2")),
            ),
        )

        assertEquals(1L, count("procedures"))
        assertEquals(2L, count("procedure_steps"))
        assertEquals(2L, count("printed_papers"))
        assertEquals(listOf("New title"), row("select title from procedures"))
        assertEquals(listOf("Art. 2"), row("select explanation from entries_into_force"))
        assertEquals(0L, count("procedure_steps where first_ingested_at <> '2026-01-01T00:00:00Z'"))
    }

    @Test
    fun `marks a law the Constitutional Court struck down`() {
        legislation.save(
            procedure.copy(sourceStatus = "Für mit dem Grundgesetz unvereinbar erklärt"),
        )

        assertEquals(
            listOf("ENACTED", "true"),
            row("select legislative_state, is_struck_down::text from procedures"),
        )
    }

    @Test
    fun `a step the source moves to another Procedure keeps when it was first stored`() {
        legislation.save(procedure)
        jdbc.sql("update procedure_steps set first_ingested_at = '2026-01-01T00:00:00Z'").update()

        legislation.save(procedure.copy(sourceId = "999", steps = listOf(procedure.steps[1])))

        assertEquals(
            listOf("999", "true"),
            row(
                """
                select p.source_id, (s.first_ingested_at = '2026-01-01T00:00:00Z')::text
                from procedure_steps s join procedures p on p.id = s.procedure_id
                where s.source_id = '2'
                """,
            ),
        )
    }

    @Test
    fun `two Procedures can cite the same Printed paper`() {
        legislation.save(procedure)
        legislation.save(
            procedure.copy(
                sourceId = "999",
                steps = listOf(procedure.steps[1].copy(sourceId = "3")),
            ),
        )

        assertEquals(2L, count("procedures"))
        assertEquals(2L, count("printed_papers"))
        assertEquals(
            2L,
            count(
                """
                procedure_steps where printed_paper_id =
                    (select id from printed_papers where document_number = '21/3207')
                """,
            ),
        )
    }

    private fun count(tableAndCondition: String) =
        jdbc.sql("select count(*) from $tableAndCondition").query(Long::class.java).single()

    private fun row(sql: String): List<String> = jdbc
        .sql(sql)
        .query { rs, _ -> (1..rs.metaData.columnCount).map { rs.getString(it) } }
        .single()
}

private val updatedAt = OffsetDateTime.parse("2026-07-29T10:00:00+02:00")

private fun bill(sourceId: String, number: String, chamber: Chamber) = SourcePrintedPaper(
    sourceId = sourceId,
    sourceType = "Gesetzentwurf",
    documentType = BILL,
    documentNumber = number,
    chamber = chamber,
    publishedOn = LocalDate.of(2025, 12, 10),
    pdfUrl = null,
)

// Shortened from the real Procedure in docs/research/dip-data-model.md.
private val procedure =
    SourceProcedure(
        source = Source.DIP,
        sourceId = "325332",
        sourceStatus = "Verkündet",
        sourceUpdatedAt = updatedAt,
        electoralTerm = 21,
        title = "Gesetz zur Beschleunigung der Anerkennungsverfahren",
        abstract = null,
        initiators = listOf("Bundesregierung"),
        requiresConsent = true,
        promulgatedOn = LocalDate.of(2026, 7, 28),
        promulgationCitation = "BGBl. I 2026 Nr. 225",
        entriesIntoForce = listOf(EntryIntoForce(LocalDate.of(2026, 7, 29), null)),
        includedBy = IncludedBy.RULE,
        steps =
        listOf(
            SourceStep(
                sourceId = "1",
                sourceUpdatedAt = updatedAt,
                title = "Gesetzentwurf",
                chamber = FEDERAL_COUNCIL,
                occurredOn = LocalDate.of(2025, 10, 10),
                printedPaper = bill("p1", "553/25", FEDERAL_COUNCIL),
            ),
            SourceStep(
                sourceId = "2",
                sourceUpdatedAt = updatedAt,
                title = "Gesetzentwurf",
                chamber = PARLIAMENT,
                occurredOn = LocalDate.of(2025, 12, 10),
                printedPaper = bill("p2", "21/3207", PARLIAMENT),
            ),
        ),
    )
