package de.poligent.legislation.document

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChunkingTest {
    @Test
    fun `a short text is one chunk`() {
        assertEquals(listOf("Ein kurzer Text."), chunkText("  Ein kurzer Text.\n"))
    }

    @Test
    fun `chunks are exact pieces of the text, overlap, and cover every word`() {
        val text = (1..1000).joinToString(" ") { "w$it" }

        val chunks = chunkText(text)

        chunks.forEach { assertTrue(it in text) }
        assertTrue(chunks.all { it.split(" ").size <= 300 })
        assertEquals("w1", chunks.first().substringBefore(" "))
        assertEquals("w1000", chunks.last().substringAfterLast(" "))
        // The second chunk starts 50 words before the first one ends.
        assertEquals("w251", chunks[1].substringBefore(" "))
    }

    @Test
    fun `a chunk ends at a sentence end near the size limit`() {
        val sentence = (1..279).joinToString(" ") { "w$it" } + "."
        val text = sentence + " " + (1..100).joinToString(" ") { "x$it" }

        assertEquals(sentence, chunkText(text).first())
    }

    @Test
    fun `an empty text has no chunks`() {
        assertEquals(emptyList(), chunkText(" \n "))
    }
}
