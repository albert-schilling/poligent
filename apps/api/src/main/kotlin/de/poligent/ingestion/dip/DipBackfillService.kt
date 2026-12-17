package de.poligent.ingestion.dip

import de.poligent.legislation.KeyDocumentApi
import de.poligent.legislation.LegislationApi
import de.poligent.legislation.Source
import org.springframework.stereotype.Service

/**
 * Loads the in-scope Procedures of an Electoral term from DIP, and the text of their Key documents,
 * into `legislation`.
 */
@Service
class DipBackfillService(
    private val dip: DipClient,
    private val scopeRules: DipScopeRules,
    private val legislation: LegislationApi,
    private val keyDocuments: KeyDocumentApi,
) {
    /**
     * Running it again updates the Procedures and fetches only the texts still missing.
     * If embedding a text fails, it stops there: the Procedures and the texts before it are saved,
     * and a rerun goes on.
     */
    fun backfill(electoralTerm: Int): BackfillResult {
        var procedures = 0
        for (procedure in dip.procedures(electoralTerm)) {
            val includedBy = scopeRules.includedBy(procedure) ?: continue
            legislation.save(procedure.toSourceProcedure(dip.steps(procedure.id), includedBy))
            procedures++
        }

        var texts = 0
        for (printedPaperId in keyDocuments.keyDocumentsWithoutText(Source.DIP)) {
            val text = dip.printedPaperText(printedPaperId) ?: continue
            keyDocuments.saveText(Source.DIP, printedPaperId, text)
            texts++
        }

        return BackfillResult(procedures, texts)
    }
}

/** How many Procedures a backfill saved, and how many Key document texts it fetched. */
data class BackfillResult(val procedures: Int, val keyDocumentTexts: Int)
