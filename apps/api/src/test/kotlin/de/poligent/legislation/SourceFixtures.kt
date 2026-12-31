package de.poligent.legislation

import de.poligent.legislation.Chamber.PARLIAMENT
import de.poligent.legislation.DocumentType.BILL
import java.time.LocalDate
import java.time.OffsetDateTime

fun bill(sourceId: String, documentNumber: String) = SourcePrintedPaper(
    sourceId = sourceId,
    sourceType = "Gesetzentwurf",
    documentType = BILL,
    documentNumber = documentNumber,
    chamber = PARLIAMENT,
    publishedOn = LocalDate.of(2026, 1, 1),
    pdfUrl = null,
)

fun procedure(sourceId: String, paper: SourcePrintedPaper) = SourceProcedure(
    source = Source.DIP,
    sourceId = sourceId,
    sourceStatus = "Noch nicht beraten",
    sourceUpdatedAt = OffsetDateTime.parse("2026-01-01T00:00:00Z"),
    electoralTerm = 21,
    title = "A bill",
    abstract = null,
    initiators = listOf("Bundesregierung"),
    requiresConsent = null,
    promulgatedOn = null,
    promulgationCitation = null,
    entriesIntoForce = emptyList(),
    includedBy = IncludedBy.RULE,
    steps = listOf(
        SourceStep(
            sourceId = "step-$sourceId",
            sourceUpdatedAt = OffsetDateTime.parse("2026-01-01T00:00:00Z"),
            title = "Gesetzentwurf",
            chamber = PARLIAMENT,
            occurredOn = LocalDate.of(2026, 1, 1),
            printedPaper = paper,
        ),
    ),
)
