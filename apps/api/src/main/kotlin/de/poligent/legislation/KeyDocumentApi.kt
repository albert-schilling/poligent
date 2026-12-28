package de.poligent.legislation

import de.poligent.legislation.document.splitSentences
import java.util.UUID

/** The text of Key documents: what other modules can save and search. */
interface KeyDocumentApi {
    /** Source IDs of the Key documents whose full text is still missing. */
    fun keyDocumentsWithoutText(source: Source): List<String>

    /**
     * Saves a Key document's full text, cuts it into chunks and embeds them. Saving it again
     * replaces the chunks.
     */
    fun saveText(source: Source, sourceId: String, text: String)

    /**
     * The chunks that best answer the question, best first: ranked by meaning and by the legal
     * terms for everyday words in the question. The [limit] is at most 50.
     */
    fun search(question: String, limit: Int): List<SearchHit>
}

/** A chunk of a Key document that a search found. */
data class SearchHit(
    /** The headings above the chunk: "Begründung › B. Besonderer Teil". Empty if it has none. */
    val headingPath: String,
    val text: String,
    val documentNumber: String,
    val pdfUrl: String?,
    /** Our IDs of the Procedures that cite the Key document. Usually one. */
    val procedureIds: List<UUID>,
    /** Cosine distance to the question: 0 is the same meaning, 2 the opposite. */
    val distance: Double,
) {
    /** The text cut into sentences, so a citation can name them by number. */
    val sentences by lazy { splitSentences(text) }
}
