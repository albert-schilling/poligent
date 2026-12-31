package de.poligent.legislation.effect

import de.poligent.legislation.document.HEADING_SEPARATOR
import de.poligent.legislation.document.Section
import de.poligent.legislation.document.cut
import de.poligent.legislation.document.sections
import de.poligent.legislation.document.sentenceStarts
import de.poligent.legislation.document.splitSentences
import de.poligent.legislation.document.wordCount

// A table has no full stops, so it can be one "sentence" of a thousand words: too long to quote.
private const val MAX_SENTENCE_WORDS = 100

/** A stretch of a Key document that the LLM reads in one call. */
internal class DocumentPart(
    /** The headings above its first sentence. Later headings are part of the text. */
    val headingPath: String,
    text: String,
) {
    /** The text in order, cut into sentences, so an Effect can cite them by number. */
    val sentences: List<String> = splitSentences(text).flatMap { sentence ->
        sentence.split(" ").chunked(MAX_SENTENCE_WORDS) { it.joinToString(" ") }
    }
}

/**
 * Cuts a Key document into parts of at most [maxWords] words, at its headings. A longer section is
 * cut between sentences. Only a single sentence over the limit makes a longer part. Together, the
 * parts hold the whole text, without overlap.
 */
internal fun documentParts(text: String, maxWords: Int): List<DocumentPart> {
    val pieces = sections(text).flatMap { section ->
        if (wordCount(section.text) <= maxWords) {
            listOf(section)
        } else {
            cut(section.text, sentenceStarts(section.text).asSequence())
                .map { Section(section.headingPath, it) }
        }
    }

    val parts = mutableListOf<MutableList<Section>>()
    var words = 0
    for (piece in pieces) {
        val pieceWords = wordCount(piece.text)
        if (parts.isEmpty() || words + pieceWords > maxWords) {
            parts.add(mutableListOf())
            words = 0
        }
        parts.last().add(piece)
        words += pieceWords
    }

    return parts.map { part ->
        DocumentPart(
            part.first().headingPath.joinToString(HEADING_SEPARATOR),
            part.joinToString("\n") { it.text },
        )
    }
}
