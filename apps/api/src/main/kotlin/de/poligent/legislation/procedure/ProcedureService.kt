package de.poligent.legislation.procedure

import de.poligent.legislation.Chamber.PARLIAMENT
import de.poligent.legislation.DocumentType.BILL
import de.poligent.legislation.DocumentType.COMMITTEE_RECOMMENDATION
import de.poligent.legislation.LegislationApi
import de.poligent.legislation.LegislativeState
import de.poligent.legislation.Source
import de.poligent.legislation.SourcePrintedPaper
import de.poligent.legislation.SourceProcedure
import de.poligent.legislation.state.dipIsStruckDown
import de.poligent.legislation.state.dipLegislativeState
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProcedureService(private val repository: ProcedureRepository) : LegislationApi {
    @Transactional
    override fun save(procedure: SourceProcedure) {
        val (legislativeState, isStruckDown) = mapState(procedure)
        val procedureId = repository.upsertProcedure(procedure, legislativeState, isStruckDown)
        repository.replaceEntriesIntoForce(procedureId, procedure.entriesIntoForce)

        for (step in procedure.steps) {
            val printedPaperId =
                step.printedPaper?.let { paper ->
                    repository.upsertPrintedPaper(procedure.source, paper, isKeyDocument(paper))
                }
            repository.upsertStep(procedure.source, procedureId, step, printedPaperId)
        }
    }
}

/**
 * Maps the source's status to our Legislative state, and whether the Constitutional Court struck
 * the law down.
 * Each source has its own statuses: a new source doesn't compile until it has a mapping here.
 */
private fun mapState(procedure: SourceProcedure): Pair<LegislativeState, Boolean> =
    with(procedure) {
        when (source) {
            Source.DIP ->
                dipLegislativeState(sourceStatus, promulgatedOn, electoralTerm) to
                    dipIsStruckDown(sourceStatus, promulgatedOn)
        }
    }

/**
 * We analyse the full text of Parliament's Bill and Committee recommendation, see Key document in
 * the glossary.
 */
private fun isKeyDocument(paper: SourcePrintedPaper) =
    paper.chamber == PARLIAMENT && paper.documentType in setOf(BILL, COMMITTEE_RECOMMENDATION)
