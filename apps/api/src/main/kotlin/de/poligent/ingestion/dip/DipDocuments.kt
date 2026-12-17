package de.poligent.ingestion.dip

import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate
import java.time.OffsetDateTime

// DIP's documents as its API returns them (spec v1.5), with only the fields we use.
// @JsonProperty holds DIP's German field name.

/** One page of a DIP list response. */
data class DipPage<T>(val numFound: Int, val cursor: String, val documents: List<T>)

/** A Procedure. */
data class DipProcedure(
    val id: String,
    @JsonProperty("wahlperiode") val electoralTerm: Int,
    @JsonProperty("titel") val title: String,
    val abstract: String? = null,
    @JsonProperty("beratungsstand") val dipStatus: String? = null,
    @JsonProperty("sachgebiet") val subjectAreas: List<String> = emptyList(),
    @JsonProperty("deskriptor") val descriptors: List<DipDescriptor> = emptyList(),
    /** Who introduced the bill, for example "Bundesregierung". */
    @JsonProperty("initiative") val initiators: List<String> = emptyList(),
    /**
     * Whether the law needs the Federal Council's consent, one note per stage, such as "Ja, laut
     * Gesetzentwurf".
     */
    @JsonProperty("zustimmungsbeduerftigkeit") val consentNotes: List<String> = emptyList(),
    @JsonProperty("verkuendung") val promulgations: List<DipPromulgation> = emptyList(),
    @JsonProperty("inkrafttreten") val entriesIntoForce: List<DipEntryIntoForce> = emptyList(),
    @JsonProperty("aktualisiert") val updatedAt: OffsetDateTime,
)

/** A Descriptor. */
data class DipDescriptor(
    val name: String,
    @JsonProperty("typ") val type: String,
    @JsonProperty("fundstelle") val isCentral: Boolean,
)

/** A promulgation in the Federal Law Gazette. */
data class DipPromulgation(
    @JsonProperty("verkuendungsdatum") val promulgatedOn: LocalDate,
    @JsonProperty("fundstelle") val citation: String,
)

/** An Entry into force. */
data class DipEntryIntoForce(
    @JsonProperty("datum") val appliesFrom: LocalDate,
    @JsonProperty("erlaeuterung") val explanation: String? = null,
)

/** A Procedure step. */
data class DipStep(
    val id: String,
    @JsonProperty("vorgang_id") val procedureId: String,
    @JsonProperty("vorgangsposition") val title: String,
    /** The Chamber: BT or BR. */
    @JsonProperty("zuordnung") val chamber: String,
    @JsonProperty("datum") val occurredOn: LocalDate,
    val abstract: String? = null,
    @JsonProperty("fundstelle") val document: DipDocument,
    @JsonProperty("aktualisiert") val updatedAt: OffsetDateTime,
)

/** The document a Procedure step refers to: a Printed paper or a plenary protocol. */
data class DipDocument(
    val id: String,
    @JsonProperty("dokumentnummer") val documentNumber: String,
    /** Drucksache (Printed paper) or Plenarprotokoll. */
    @JsonProperty("dokumentart") val kind: String,
    /** The Printed paper's type, for example Gesetzentwurf (Bill). */
    @JsonProperty("drucksachetyp") val printedPaperType: String? = null,
    /** The Chamber that published it: BT or BR. */
    @JsonProperty("herausgeber") val chamber: String,
    @JsonProperty("datum") val publishedOn: LocalDate,
    @JsonProperty("pdf_url") val pdfUrl: String? = null,
)

/** A Printed paper with its full text. */
data class DipPrintedPaperText(val text: String? = null)
