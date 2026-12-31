package de.poligent.legislation.effect

import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DocumentPartTest {
    private val bill = """
        A. Problem und Ziel
        Der Lohn ist zu niedrig.
        B. Lösung
        Der Lohn steigt.
        Begründung
        A. Allgemeiner Teil
        Das hilft. Es ist nötig. Es ist gerecht.
    """.trimIndent()

    @Test
    fun `cuts at headings and between the sentences of a long section`() {
        val parts = documentParts(bill, maxWords = 10)

        assertEquals(
            listOf(
                "Vorblatt › A. Problem und Ziel",
                "Vorblatt › B. Lösung",
                "Begründung › A. Allgemeiner Teil",
            ),
            parts.map { it.headingPath }.distinct(),
        )
        assertEquals(
            listOf("Es ist gerecht."),
            parts.last().sentences,
        )
    }

    @Test
    fun `reads a short document in one part`() {
        assertEquals(1, documentParts(bill, maxWords = 1000).size)
    }

    @Test
    fun `reads all of a real document, in order and verbatim`() {
        val text = keyDocumentText("285353")

        val parts = documentParts(text, maxWords = 100)
        val whole = documentParts(text, maxWords = 100_000).single()

        assertTrue(parts.size > 3)
        assertEquals(
            whole.sentences.joinToString(" "),
            parts.flatMap { it.sentences }.joinToString(" "),
        )
    }

    @Test
    fun `cuts a table without full stops into short pieces`() {
        val table = (1..250).joinToString(" ") { "Zelle" }

        val sentences = documentParts(table, maxWords = 1000).single().sentences

        assertEquals(listOf(100, 100, 50), sentences.map { it.split(" ").size })
        assertContains(table, sentences.first())
    }

    private fun keyDocumentText(id: String): String {
        val file = javaClass.getResource("/dip/labor-law/printed-paper-text-$id.json")!!
        return JsonMapper().readTree(file.readText())["text"].asString()
    }
}
