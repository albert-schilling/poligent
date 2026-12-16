package de.poligent.ingestion.dip

import de.poligent.legislation.LegislationApi
import org.springframework.stereotype.Service

/** Loads the in-scope Procedures of an Electoral term from DIP and hands them to `legislation`. */
@Service
class DipBackfillService(
    private val dip: DipClient,
    private val scopeRules: DipScopeRules,
    private val legislation: LegislationApi,
) {
    /** Returns how many Procedures it saved. Running it again updates them. */
    fun backfill(electoralTerm: Int): Int {
        var saved = 0

        for (procedure in dip.procedures(electoralTerm)) {
            val includedBy = scopeRules.includedBy(procedure) ?: continue
            legislation.save(procedure.toSourceProcedure(dip.steps(procedure.id), includedBy))
            saved++
        }

        return saved
    }
}
