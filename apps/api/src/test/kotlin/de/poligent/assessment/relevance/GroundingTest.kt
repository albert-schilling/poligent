package de.poligent.assessment.relevance

import de.poligent.assessment.relevance.Verdict.NOT_RELEVANT
import de.poligent.assessment.relevance.Verdict.POSSIBLY_RELEVANT
import de.poligent.assessment.relevance.Verdict.RELEVANT
import de.poligent.legislation.SearchHit
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class GroundingTest {
    private val passages = listOf(
        passage("21/1", "Der Mindestlohn steigt auf 15 Euro. Er gilt ab\n1. Januar 2027."),
        passage("21/2", "Beamte sind ausgenommen."),
    )

    @Test
    fun `copies the sentences a citation names, in order`() {
        val assessment = ground(answer(RELEVANT, ModelCitation(1, listOf(2, 1))), passages)

        assertEquals(RELEVANT, assessment.verdict)
        assertEquals(
            listOf("Der Mindestlohn steigt auf 15 Euro. Er gilt ab 1. Januar 2027."),
            assessment.citations.map { it.quote },
        )
        assertEquals(listOf("21/1"), assessment.citations.map { it.documentNumber })
    }

    @Test
    fun `quotes the first three sentences the model names`() {
        val long = passage("21/3", "Eins. Zwei. Drei. Vier.")

        val assessment =
            ground(answer(RELEVANT, ModelCitation(1, listOf(4, 3, 2, 1))), listOf(long))

        assertEquals(listOf("Zwei. Drei. Vier."), assessment.citations.map { it.quote })
    }

    @Test
    fun `quotes a passage once, however often it is cited`() {
        val long = passage("21/3", "Eins. Zwei. Drei. Vier.")

        val assessment = ground(
            answer(RELEVANT, ModelCitation(1, listOf(1, 2)), ModelCitation(1, listOf(2, 3, 4))),
            listOf(long),
        )

        assertEquals(listOf("Eins. Zwei. Drei."), assessment.citations.map { it.quote })
    }

    @Test
    fun `marks skipped sentences with an ellipsis`() {
        val long = passage("21/3", "Eins. Zwei. Drei. Vier.")

        val assessment = ground(answer(RELEVANT, ModelCitation(1, listOf(4, 1, 2))), listOf(long))

        assertEquals(listOf("Eins. Zwei. … Vier."), assessment.citations.map { it.quote })
    }

    @Test
    fun `drops sentences and passages that don't exist`() {
        val assessment = ground(
            answer(
                NOT_RELEVANT,
                ModelCitation(2, listOf(1, 2)),
                ModelCitation(3, listOf(1)),
                ModelCitation(1, emptyList()),
            ),
            passages,
        )

        assertEquals(listOf("Beamte sind ausgenommen."), assessment.citations.map { it.quote })
    }

    @Test
    fun `relevant left without a citation becomes possibly relevant`() {
        val assessment = ground(answer(RELEVANT, ModelCitation(2, listOf(5))), passages)

        assertEquals(POSSIBLY_RELEVANT, assessment.verdict)
        assertEquals(emptyList(), assessment.citations)
    }

    @Test
    fun `not relevant stays not relevant without a citation`() {
        val assessment = ground(answer(NOT_RELEVANT, ModelCitation(2, listOf(5))), passages)

        assertEquals(NOT_RELEVANT, assessment.verdict)
    }

    @Test
    fun `nothing found has no Verdict and no citations`() {
        val answer = answer(RELEVANT, ModelCitation(1, listOf(1))).copy(nothingFound = true)

        val assessment = ground(answer, passages)

        assertEquals(null, assessment.verdict)
        assertEquals(emptyList(), assessment.citations)
    }
}

private fun answer(verdict: Verdict, vararg citations: ModelCitation) =
    ModelAnswer("Because.", citations.toList(), nothingFound = false, verdict = verdict)

private fun passage(documentNumber: String, text: String) =
    SearchHit("", text, documentNumber, pdfUrl = null, procedureIds = emptyList(), distance = 0.1)
