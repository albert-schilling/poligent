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
    fun `is empty without an everyday word`() {
        assertEquals("", keywordQuery("Steigt der Mindestlohn?"))
    }
}
