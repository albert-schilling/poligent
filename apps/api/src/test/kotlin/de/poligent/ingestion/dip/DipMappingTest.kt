package de.poligent.ingestion.dip

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class DipMappingTest {
    @Test
    fun `the latest consent note decides`() {
        assertEquals(
            true,
            requiresConsent(listOf("Nein, laut Gesetzentwurf (Drs 21/1)", "Ja, laut Bundestag")),
        )
        assertEquals(false, requiresConsent(listOf("Nein, laut Gesetzentwurf (Drs 21/1)")))
        assertEquals(null, requiresConsent(listOf("Ohne Angabe, laut Gesetzesantrag")))
        assertEquals(null, requiresConsent(emptyList()))
    }
}
