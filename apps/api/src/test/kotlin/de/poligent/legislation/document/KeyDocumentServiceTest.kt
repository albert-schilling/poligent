package de.poligent.legislation.document

import de.poligent.FakeEmbeddingConfiguration
import de.poligent.FakeEmbeddingModel
import de.poligent.TestcontainersConfiguration
import de.poligent.legislation.Chamber.PARLIAMENT
import de.poligent.legislation.DocumentType.BILL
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
import java.util.UUID
import kotlin.test.assertEquals

@SpringBootTest
@Import(TestcontainersConfiguration::class, FakeEmbeddingConfiguration::class)
@Transactional
class KeyDocumentServiceTest(
    private val legislation: LegislationApi,
    private val keyDocuments: KeyDocumentService,
    private val jdbc: JdbcClient,
    private val embeddingModel: FakeEmbeddingModel,
) {
    @Test
    fun `lists Key documents without text until their text is saved`() {
        legislation.save(procedure("1", bill("bill-1", "21/1")))
        assertEquals(listOf("bill-1"), keyDocuments.keyDocumentsWithoutText(Source.DIP))

        keyDocuments.saveText(Source.DIP, "bill-1", "Der Mindestlohn steigt.")

        assertEquals(emptyList(), keyDocuments.keyDocumentsWithoutText(Source.DIP))
    }

    @Test
    fun `saving the text again replaces the chunks`() {
        legislation.save(procedure("1", bill("bill-1", "21/1")))

        keyDocuments.saveText(Source.DIP, "bill-1", (1..400).joinToString(" ") { "Wort$it" })
        keyDocuments.saveText(Source.DIP, "bill-1", "Nur noch ein Satz.")

        assertEquals(
            listOf("Nur noch ein Satz."),
            jdbc.sql("select text from chunks").query(String::class.java).list(),
        )
    }

    @Test
    fun `search finds the closest chunk with its Printed paper and Procedure`() {
        legislation.save(procedure("1", bill("bill-1", "21/1")))
        legislation.save(procedure("2", bill("bill-2", "21/2")))
        keyDocuments.saveText(
            Source.DIP,
            "bill-1",
            "Arbeitgeber zahlen bei Aufträgen des Bundes Tariflohn.",
        )
        keyDocuments.saveText(Source.DIP, "bill-2", "Das Elterngeld wird für Eltern vereinfacht.")

        val hits = keyDocuments.search("Bekommen Eltern mehr Elterngeld?", 2)

        assertEquals(listOf("21/2", "21/1"), hits.map { it.documentNumber })
        assertEquals(
            jdbc
                .sql("select id from procedures where source_id = '2'")
                .query(UUID::class.java)
                .list(),
            hits.first().procedureIds,
        )
    }

    @Test
    fun `embeds a chunk with its headings and finds it with them`() {
        legislation.save(procedure("1", bill("bill-1", "21/1")))
        val text = listOf(
            "A. Problem und Ziel",
            "Der Mindestlohn ist zu niedrig.",
            "B. Lösung",
            "Er steigt.",
            "C. Alternativen",
            "Keine.",
        ).joinToString("\n")

        keyDocuments.saveText(Source.DIP, "bill-1", text)
        val embedded = embeddingModel.inputs.last()
        val hit = keyDocuments.search("Steigt der Mindestlohn?", 1).single()

        assertEquals("Vorblatt\n\n$text", embedded)
        assertEquals("Vorblatt", hit.headingPath)
    }

    @Test
    fun `finds the legal term for an everyday word by keyword`() {
        legislation.save(procedure("1", bill("bill-1", "21/1")))
        legislation.save(procedure("2", bill("bill-2", "21/2")))
        // Closer in meaning and saved first, so only the keyword ranking can put bill-1 on top.
        keyDocuments.saveText(
            Source.DIP,
            "bill-2",
            "Eltern haben mit einem Kind Anspruch auf Elterngeld.",
        )
        keyDocuments.saveText(
            Source.DIP,
            "bill-1",
            "Für geringfügige Beschäftigung gilt das nicht.",
        )

        val question = "Habe ich mit einem Minijob Anspruch?"
        fun numbers(ranking: Ranking) =
            keyDocuments.search(question, 2, ranking).map { it.documentNumber }

        assertEquals(listOf("21/2", "21/1"), numbers(Ranking.SEMANTIC))
        assertEquals(listOf("21/1"), numbers(Ranking.KEYWORD))
        assertEquals(listOf("21/1", "21/2"), numbers(Ranking.COMBINED))
    }

    @Test
    fun `chunks with the same keyword score are ranked by meaning`() {
        legislation.save(procedure("1", bill("bill-1", "21/1")))
        legislation.save(procedure("2", bill("bill-2", "21/2")))
        // The far chunk is saved first, so the order of insertion can't pass for the right one.
        keyDocuments.saveText(
            Source.DIP,
            "bill-1",
            "Für geringfügige Beschäftigung gilt das nicht.",
        )
        keyDocuments.saveText(
            Source.DIP,
            "bill-2",
            "Anspruch mit einem Minijob: geringfügige Beschäftigung zählt.",
        )

        val question = "Habe ich mit einem Minijob Anspruch?"
        val hits = keyDocuments.search(question, 2, Ranking.KEYWORD)

        assertEquals(listOf("21/2", "21/1"), hits.map { it.documentNumber })
    }

    @Test
    fun `search puts the model's query prefix before the question`() {
        keyDocuments.search("Steigt der Mindestlohn?", 1)

        assertEquals("query: Steigt der Mindestlohn?", embeddingModel.inputs.last())
    }
}

private fun bill(sourceId: String, documentNumber: String) = SourcePrintedPaper(
    sourceId = sourceId,
    sourceType = "Gesetzentwurf",
    documentType = BILL,
    documentNumber = documentNumber,
    chamber = PARLIAMENT,
    publishedOn = LocalDate.of(2026, 1, 1),
    pdfUrl = null,
)

private fun procedure(sourceId: String, paper: SourcePrintedPaper) = SourceProcedure(
    source = Source.DIP,
    sourceId = sourceId,
    sourceStatus = "Noch nicht beraten",
    sourceUpdatedAt = OffsetDateTime.parse("2026-01-01T00:00:00Z"),
    electoralTerm = 21,
    title = "A bill",
    abstract = null,
    initiators = listOf("Bundesregierung"),
    requiresConsent = null,
    promulgatedOn = null,
    promulgationCitation = null,
    entriesIntoForce = emptyList(),
    includedBy = IncludedBy.RULE,
    steps = listOf(
        SourceStep(
            sourceId = "step-$sourceId",
            sourceUpdatedAt = OffsetDateTime.parse("2026-01-01T00:00:00Z"),
            title = "Gesetzentwurf",
            chamber = PARLIAMENT,
            occurredOn = LocalDate.of(2026, 1, 1),
            printedPaper = paper,
        ),
    ),
)
