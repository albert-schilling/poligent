package de.poligent.assessment.relevance

import de.poligent.assessment.relevance.Verdict.NOT_RELEVANT
import de.poligent.assessment.relevance.Verdict.POSSIBLY_RELEVANT
import de.poligent.assessment.relevance.Verdict.RELEVANT
import de.poligent.legislation.SearchHit
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class GroundingTest {
    private val passages = listOf(
        passage("21/1", "Der Mindest-\nlohn steigt auf 15 Euro."),
        passage("21/2", "Beamte sind ausgenommen."),
    )

    @Test
    fun `keeps quotes found in the passage they name, across line-end hyphens`() {
        val assessment =
            ground(answer(RELEVANT, ModelCitation(1, "Der Mindestlohn steigt")), passages)

        assertEquals(RELEVANT, assessment.verdict)
        assertEquals(listOf("21/1"), assessment.citations.map { it.documentNumber })
    }

    @Test
    fun `drops quotes that are not in the passage they name`() {
        val assessment = ground(
            answer(
                NOT_RELEVANT,
                ModelCitation(1, "Beamte sind ausgenommen."),
                ModelCitation(3, "Beamte sind ausgenommen."),
                ModelCitation(2, " "),
                ModelCitation(2, "Beamte sind ausgenommen."),
            ),
            passages,
        )

        assertEquals(listOf("21/2"), assessment.citations.map { it.documentNumber })
    }

    @Test
    fun `relevant left without a citation becomes possibly relevant`() {
        val assessment = ground(answer(RELEVANT, ModelCitation(1, "Beamte")), passages)

        assertEquals(POSSIBLY_RELEVANT, assessment.verdict)
        assertEquals(emptyList(), assessment.citations)
    }

    @Test
    fun `not relevant stays not relevant without a citation`() {
        val assessment = ground(answer(NOT_RELEVANT, ModelCitation(1, "Beamte")), passages)

        assertEquals(NOT_RELEVANT, assessment.verdict)
    }

    @Test
    fun `nothing found has no Verdict and no citations`() {
        val answer = answer(RELEVANT, ModelCitation(1, "Der Mindestlohn")).copy(nothingFound = true)

        val assessment = ground(answer, passages)

        assertEquals(null, assessment.verdict)
        assertEquals(emptyList(), assessment.citations)
    }
}

private fun answer(verdict: Verdict, vararg citations: ModelCitation) =
    ModelAnswer("Because.", citations.toList(), nothingFound = false, verdict = verdict)

private fun passage(documentNumber: String, text: String) =
    SearchHit(text, documentNumber, pdfUrl = null, procedureIds = emptyList(), distance = 0.1)
