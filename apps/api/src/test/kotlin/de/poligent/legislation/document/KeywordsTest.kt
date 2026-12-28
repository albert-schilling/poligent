package de.poligent.legislation.document

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class KeywordsTest {
    @Test
    fun `searches the legal terms for everyday words as phrases`() {
        assertEquals(
            "\"geringfügige Beschäftigung\" or \"geringfügige Beschäftigungsverhältnisse\" " +
                "or \"geringfügig Beschäftigte\"",
            keywordQuery("Meine Minijobs"),
        )
    }

    @Test
    fun `ignores hyphens inside a word`() {
        assertEquals(keywordQuery("Minijob"), keywordQuery("Mini-Job"))
        assertEquals("\"mobile Arbeit\" or \"Telearbeit\"", keywordQuery("Home-Office"))
    }

    @Test
    fun `finds an everyday word after a hyphen`() {
        assertEquals(keywordQuery("Minijob"), keywordQuery("Teilzeit-Minijob"))
    }

    @Test
    fun `finds other forms of an everyday word`() {
        assertEquals("\"schwerbehinderte Menschen\"", keywordQuery("Schwerbehinderung"))
        assertEquals("\"Mehrarbeit\"", keywordQuery("Überstunde"))
    }

    @Test
    fun `is empty without an everyday word`() {
        assertEquals("", keywordQuery("Steigt der Mindestlohn?"))
    }
}
