package de.poligent.ingestion.dip

import de.poligent.legislation.Chamber
import de.poligent.legislation.DocumentType
import de.poligent.legislation.DocumentType.AMENDMENT
import de.poligent.legislation.DocumentType.BILL
import de.poligent.legislation.DocumentType.COMMITTEE_RECOMMENDATION
import de.poligent.legislation.DocumentType.DECISION
import de.poligent.legislation.DocumentType.OTHER
import de.poligent.legislation.DocumentType.STATEMENT
import de.poligent.legislation.EntryIntoForce
import de.poligent.legislation.IncludedBy
import de.poligent.legislation.Source
import de.poligent.legislation.SourcePrintedPaper
import de.poligent.legislation.SourceProcedure
import de.poligent.legislation.SourceStep

// Translates DIP's documents into the terms of `legislation`.

fun DipProcedure.toSourceProcedure(steps: List<DipStep>, includedBy: IncludedBy): SourceProcedure {
    // A law promulgated in parts has one promulgation per part. It became law with the first.
    val promulgation = promulgations.minByOrNull { it.promulgatedOn }

    return SourceProcedure(
        source = Source.DIP,
        sourceId = id,
        sourceStatus = dipStatus,
        sourceUpdatedAt = updatedAt,

        electoralTerm = electoralTerm,
        title = title,
        abstract = abstract,
        initiators = initiators,

        requiresConsent = requiresConsent(consentNotes),
        promulgatedOn = promulgation?.promulgatedOn,
        promulgationCitation = promulgation?.citation,
        entriesIntoForce = entriesIntoForce.map { EntryIntoForce(it.appliesFrom, it.explanation) },

        includedBy = includedBy,
        steps = steps.map { it.toSourceStep() },
    )
}

private fun DipStep.toSourceStep() = SourceStep(
    sourceId = id,
    sourceUpdatedAt = updatedAt,
    title = title,
    chamber = chamber(chamber),
    occurredOn = occurredOn,
    // Plenary protocols aren't stored.
    printedPaper = document.takeIf { it.kind == "Drucksache" }?.toSourcePrintedPaper(),
)

private fun DipDocument.toSourcePrintedPaper() = SourcePrintedPaper(
    sourceId = id,
    sourceType = printedPaperType,
    documentType = documentTypesByDipType[printedPaperType] ?: OTHER,
    documentNumber = documentNumber,
    chamber = chamber(chamber),
    publishedOn = publishedOn,
    pdfUrl = pdfUrl,
)

/**
 * DIP adds a note per stage, so the last one decides: "Nein, laut Gesetzentwurf", then "Ja, laut
 * Verkündung".
 */
internal fun requiresConsent(notes: List<String>): Boolean? {
    val latest = notes.lastOrNull() ?: return null
    return when {
        latest.startsWith("Ja,") -> true
        latest.startsWith("Nein,") -> false
        else -> null
    }
}

private fun chamber(dipChamber: String) = when (dipChamber) {
    "BT" -> Chamber.PARLIAMENT
    "BR" -> Chamber.FEDERAL_COUNCIL
    else -> error("Unknown DIP chamber: $dipChamber")
}

// The Printed paper types seen in term 21. Others are OTHER, such as "Unterrichtung" or "Bericht".
private val documentTypesByDipType: Map<String, DocumentType> = mapOf(
    "Gesetzentwurf" to BILL,
    "Gesetzesantrag" to BILL,
    "Beschlussempfehlung und Bericht" to COMMITTEE_RECOMMENDATION,
    "Empfehlungen" to COMMITTEE_RECOMMENDATION,
    "Änderungsantrag" to AMENDMENT,
    "Stellungnahme" to STATEMENT,
    "Gesetzesbeschluss" to DECISION,
    "Beschluss" to DECISION,
)
