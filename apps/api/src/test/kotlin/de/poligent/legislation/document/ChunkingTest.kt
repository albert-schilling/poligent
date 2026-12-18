package de.poligent.legislation.document

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChunkingTest {
    @Test
    fun `merges small sections under the same heading`() {
        val text = "A. Problem\nDer Lohn ist niedrig.\nB. Lösung\nEr steigt.\nC. Alternativen\n" +
            "Keine."

        assertEquals(listOf(Chunk("Vorblatt", text)), chunkText(text))
    }

    @Test
    fun `keeps parts apart`() {
        val text = "A. Problem\nText.\nArtikel 1\nInkrafttreten\nText.\nBegründung\nText."

        assertEquals(
            listOf(
                "Vorblatt › A. Problem",
                "Gesetzestext › Artikel 1 (Inkrafttreten)",
                "Begründung",
            ),
            chunkText(text).map { it.headingPath },
        )
    }

    @Test
    fun `splits a long section at its numbered paragraphs`() {
        val text =
            "A. Problem\nText.\nArtikel 1\nÄnderung\n(1) ${words(200)}.\n(2) ${words(200)}." +
                "\nBegründung\nText."

        val chunks = chunkText(text).filter { it.headingPath.endsWith("Artikel 1 (Änderung)") }

        assertEquals(
            listOf("Artikel 1\nÄnderung\n(1)", "(2)"),
            chunks.map { it.text.substringBefore(" w1 ") },
        )
    }

    @Test
    fun `splits a long paragraph at sentences and repeats the lead-in of a list`() {
        val leadIn = "Der Ausländer darf arbeiten, wenn"
        val text = "A. Problem\nText.\n§ 1\nErwerbstätigkeit\n(1) Erst ${words(250)}. $leadIn" +
            "\n1. ${words(100)},\n2. ${words(100)}.\nBegründung\nText."

        val chunks = chunkText(text).filter { it.headingPath.endsWith("§ 1 (Erwerbstätigkeit)") }

        assertEquals(2, chunks.size)
        assertTrue(chunks[0].text.endsWith(leadIn))
        assertEquals("$leadIn\n1.", chunks[1].text.substringBefore(" w1"))
    }

    @Test
    fun `cuts a table without sentence ends every 300 words, without overlap`() {
        val table = words(700)
        val text = "A. Problem\nText.\nArtikel 1\nTabelle\n$table\nBegründung\nText."

        val chunks = chunkText(text).filter { it.headingPath.endsWith("Artikel 1 (Tabelle)") }

        // "Artikel 1 Tabelle" and w1 to w297 make the first 300 words.
        assertEquals(listOf(300, 300, 103), chunks.map { it.text.split(Regex("\\s+")).size })
        assertTrue(chunks[0].text.endsWith(" w297"))
        assertTrue(chunks[1].text.startsWith("w298 "))
    }

    @Test
    fun `cuts a text without headings by word count, with overlap`() {
        val text = (1..1000).joinToString(" ") { "w$it" }

        val chunks = chunkText(text)

        assertTrue(chunks.all { it.headingPath.isEmpty() && it.text in text })
        assertTrue(chunks.all { it.text.split(" ").size <= 300 })
        assertEquals("w1", chunks.first().text.substringBefore(" "))
        assertEquals("w1000", chunks.last().text.substringAfterLast(" "))
        // The second chunk starts 50 words before the first one ends.
        assertEquals("w251", chunks[1].text.substringBefore(" "))
    }

    @Test
    fun `a word-count chunk ends at a sentence end near the size limit`() {
        val sentence = (1..279).joinToString(" ") { "w$it" } + "."
        val text = sentence + " " + (1..100).joinToString(" ") { "x$it" }

        assertEquals(sentence, chunkByWords(text).first())
    }

    @Test
    fun `an empty text has no chunks`() {
        assertEquals(emptyList(), chunkText(" \n "))
    }

    @Test
    fun `embeds the headings with the text`() {
        assertEquals("Vorblatt\n\nText.", Chunk("Vorblatt", "Text.").embeddedText)
        assertEquals("Text.", Chunk("", "Text.").embeddedText)
    }
}

private fun words(count: Int) = (1..count).joinToString(" ") { "w$it" }
