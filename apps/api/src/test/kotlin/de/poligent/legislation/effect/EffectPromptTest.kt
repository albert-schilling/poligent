package de.poligent.legislation.effect

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class EffectPromptTest {
    @Test
    fun `the prompt version changes with the schema and the part size`() {
        val version = promptVersion("schema", 3000)

        assertEquals(version, promptVersion("schema", 3000))
        assertNotEquals(version, promptVersion("other schema", 3000))
        assertNotEquals(version, promptVersion("schema", 2000))
    }
}
