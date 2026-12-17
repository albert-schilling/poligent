package de.poligent.legislation.state

import de.poligent.legislation.LegislativeState.DECISION_READY
import de.poligent.legislation.LegislativeState.ENACTED
import de.poligent.legislation.LegislativeState.FAILED
import de.poligent.legislation.LegislativeState.INTRODUCED
import de.poligent.legislation.LegislativeState.IN_DELIBERATION
import de.poligent.legislation.LegislativeState.MERGED
import de.poligent.legislation.LegislativeState.PASSED
import de.poligent.legislation.LegislativeState.UNKNOWN
import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals

private val promulgated = LocalDate.of(2026, 7, 28)
private const val CURRENT = CURRENT_ELECTORAL_TERM
private const val PAST = CURRENT_ELECTORAL_TERM - 1

class DipLegislativeStateTest {
    @Test
    fun `maps DIP statuses of the current term`() {
        assertEquals(INTRODUCED, dipLegislativeState("Noch nicht beraten", null, CURRENT))
        assertEquals(IN_DELIBERATION, dipLegislativeState("Überwiesen", null, CURRENT))
        assertEquals(
            DECISION_READY,
            dipLegislativeState("Beschlussempfehlung liegt vor", null, CURRENT),
        )
        assertEquals(PASSED, dipLegislativeState("Verabschiedet", null, CURRENT))
        assertEquals(FAILED, dipLegislativeState("Abgelehnt", null, CURRENT))
        assertEquals(
            MERGED,
            dipLegislativeState("Zusammengeführt mit... (siehe Vorgangsablauf)", null, CURRENT),
        )
    }

    @Test
    fun `a promulgation date always means enacted`() {
        assertEquals(ENACTED, dipLegislativeState("Verkündet", promulgated, CURRENT))
        assertEquals(ENACTED, dipLegislativeState("Abgeschlossen", promulgated, PAST))
        assertEquals(
            ENACTED,
            dipLegislativeState("Für mit dem Grundgesetz unvereinbar erklärt", promulgated, PAST),
        )
    }

    @Test
    fun `enacted without a promulgation date is unknown`() {
        assertEquals(UNKNOWN, dipLegislativeState("Verkündet", null, CURRENT))
    }

    @Test
    fun `an unfinished Procedure of a past term has lapsed`() {
        assertEquals(FAILED, dipLegislativeState("Den Ausschüssen zugewiesen", null, PAST))
        assertEquals(FAILED, dipLegislativeState("Verabschiedet", null, PAST))
        assertEquals(FAILED, dipLegislativeState(null, null, PAST))
    }

    @Test
    fun `a past term keeps its final state`() {
        assertEquals(
            MERGED,
            dipLegislativeState("Zusammengeführt mit... (siehe Vorgangsablauf)", null, PAST),
        )
        assertEquals(FAILED, dipLegislativeState("Zurückgezogen", null, PAST))
    }

    @Test
    fun `an unknown or missing status is unknown`() {
        assertEquals(UNKNOWN, dipLegislativeState("Neuer Status", null, CURRENT))
        assertEquals(UNKNOWN, dipLegislativeState(null, null, CURRENT))
    }
}
