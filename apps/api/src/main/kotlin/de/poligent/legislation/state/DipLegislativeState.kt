package de.poligent.legislation.state

import de.poligent.legislation.LegislativeState
import de.poligent.legislation.LegislativeState.DECISION_READY
import de.poligent.legislation.LegislativeState.ENACTED
import de.poligent.legislation.LegislativeState.FAILED
import de.poligent.legislation.LegislativeState.INTRODUCED
import de.poligent.legislation.LegislativeState.IN_DELIBERATION
import de.poligent.legislation.LegislativeState.MERGED
import de.poligent.legislation.LegislativeState.PASSED
import de.poligent.legislation.LegislativeState.UNKNOWN
import java.time.LocalDate

/** Parliament's current Electoral term. When it ends, every unfinished Procedure lapses. */
const val CURRENT_ELECTORAL_TERM = 21

// The DIP status of an enacted law the Federal Constitutional Court declared incompatible with the
// Basic Law.
private const val STRUCK_DOWN_STATUS = "Für mit dem Grundgesetz unvereinbar erklärt"

// Every DIP status seen in Electoral terms 18 to 21, see docs/research/dip-ingestion.md.
private val statesByDipStatus =
    mapOf(
        "Noch nicht beraten" to INTRODUCED,
        "Dem Bundestag zugeleitet - Noch nicht beraten" to INTRODUCED,
        "Dem Bundesrat zugeleitet - Noch nicht beraten" to INTRODUCED,
        "1. Durchgang im Bundesrat abgeschlossen" to INTRODUCED,
        "Einbringung beschlossen" to INTRODUCED,
        "Den Ausschüssen zugewiesen" to IN_DELIBERATION,
        "Überwiesen" to IN_DELIBERATION,
        "Im Vermittlungsverfahren" to IN_DELIBERATION,
        "Beschlussempfehlung liegt vor" to DECISION_READY,
        "Verabschiedet" to PASSED,
        "Bundesrat hat zugestimmt" to PASSED,
        "Bundesrat hat Vermittlungsausschuss nicht angerufen" to PASSED,
        "Verkündet" to ENACTED,
        STRUCK_DOWN_STATUS to ENACTED,
        "Abgelehnt" to FAILED,
        "Für erledigt erklärt" to FAILED,
        "Einbringung abgelehnt" to FAILED,
        "Bundesrat hat Zustimmung versagt" to FAILED,
        "Erledigt durch Ablauf der Wahlperiode" to FAILED,
        "Zurückgezogen" to FAILED,
        "Abgeschlossen" to FAILED,
        "Zusammengeführt mit... (siehe Vorgangsablauf)" to MERGED,
    )

private val finalStates = setOf(ENACTED, MERGED, FAILED)

/**
 * Maps a DIP Procedure to its Legislative state, in this order:
 * 1. A promulgation date always means ENACTED.
 * 2. A Procedure of a past Electoral term without a final state has lapsed: FAILED.
 * 3. Otherwise the DIP status decides. An unknown status, or ENACTED without a promulgation date,
 *    is UNKNOWN.
 */
fun dipLegislativeState(
    dipStatus: String?,
    promulgatedOn: LocalDate?,
    electoralTerm: Int,
): LegislativeState {
    if (promulgatedOn != null) return ENACTED

    val state = statesByDipStatus[dipStatus]
    return when {
        electoralTerm < CURRENT_ELECTORAL_TERM && state !in finalStates -> FAILED
        state == null || state == ENACTED -> UNKNOWN
        else -> state
    }
}

/** Whether the Federal Constitutional Court struck down the enacted law. */
fun dipIsStruckDown(dipStatus: String?, promulgatedOn: LocalDate?) =
    promulgatedOn != null && dipStatus == STRUCK_DOWN_STATUS
