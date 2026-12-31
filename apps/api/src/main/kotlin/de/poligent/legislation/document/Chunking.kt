package de.poligent.legislation.document

// A few hundred words fit the embedding model well and keep a hit specific enough to cite.
private const val MAX_WORDS = 300

// A text with fewer sections has no structure we know, so it is cut by word count.
private const val MIN_SECTIONS = 3

// Only for text cut by word count: a passage cut at a boundary is still whole in one chunk.
private const val OVERLAP_WORDS = 50

// How far back from the size limit a word-count chunk may end early, at the end of a sentence.
private const val SENTENCE_END_LOOKBACK_WORDS = 60

internal const val HEADING_SEPARATOR = " › "

private val wordPattern = Regex("""\S+""")

/** A line that starts a numbered paragraph: "(2) Der Arbeitgeber". */
private val paragraphStart = Regex("""\n[ \t]*(?=\(\d+[a-z]?\)\s)""")

/** A sentence that is a list item: "1. das Asylverfahren", "b) die". */
private val listItem = Regex("""\s*(\d{1,3}[a-z]?\.|[a-z]{1,3}\))\s[\s\S]*""")

/**
 * A piece of a Key document to embed, with the headings above it. Its text is the document's text,
 * but not always one exact substring: merged sections are joined with a line break, and a repeated
 * lead-in stands before the list items it belongs to.
 */
data class Chunk(
    /** The headings above the text, outermost first: "Begründung › B. Besonderer Teil". */
    val headingPath: String,
    val text: String,
) {
    /** What gets embedded: the headings tell the model what the text is about. */
    val embeddedText get() = if (headingPath.isEmpty()) text else "$headingPath\n\n$text"
}

/**
 * Cuts a Key document into chunks along its headings. Small neighbouring sections under the same
 * heading are merged, and sections over [MAX_WORDS] words are split at numbered paragraphs, then
 * at sentences. A text without known headings is cut by word count.
 */
fun chunkText(text: String): List<Chunk> {
    val sections = sections(text)
    if (sections.size < MIN_SECTIONS) return chunkByWords(text).map { Chunk("", it) }

    return merge(sections.flatMap(::split)).map { section ->
        Chunk(section.headingPath.joinToString(HEADING_SEPARATOR), section.text.trim())
    }
}

/** Splits a section over [MAX_WORDS] at numbered paragraphs, and those that are still too long. */
private fun split(section: Section): List<Section> {
    if (wordCount(section.text) <= MAX_WORDS) return listOf(section)

    val units = cut(section.text, paragraphStart.findAll(section.text).map { it.range.last + 1 })
        .flatMap { paragraph ->
            if (wordCount(paragraph) <= MAX_WORDS) {
                listOf(paragraph)
            } else {
                cut(paragraph, sentenceStarts(paragraph).asSequence())
            }
        }
        .flatMap { unit -> if (wordCount(unit) <= MAX_WORDS) listOf(unit) else cutByWords(unit) }

    return pack(units).map { Section(section.headingPath, it) }
}

/**
 * Packs paragraphs and sentences into pieces of at most [MAX_WORDS] words. A piece that starts
 * inside a list repeats the sentence that leads into the list, so its items keep their meaning.
 */
private fun pack(units: List<String>): List<String> {
    val pieces = mutableListOf<String>()
    var piece = ""
    var leadIn = ""

    for (unit in units) {
        val isListItem = unit.matches(listItem)
        if (piece.isNotBlank() && wordCount(piece) + wordCount(unit) > MAX_WORDS) {
            pieces += piece
            val repeatsLeadIn = isListItem && wordCount(leadIn) + wordCount(unit) <= MAX_WORDS
            piece = if (repeatsLeadIn) leadIn.trim() + "\n" else ""
        }
        piece += unit
        if (!isListItem) leadIn = unit
    }
    pieces += piece

    return pieces.filter { it.isNotBlank() }
}

/** Merges neighbouring sections while they fit in [MAX_WORDS] words and share a heading. */
private fun merge(sections: List<Section>): List<Section> {
    val merged = mutableListOf<Section>()

    for (section in sections) {
        val last = merged.lastOrNull()
        val shared = last?.let { sharedHeadings(it.headingPath, section.headingPath) }
        if (last != null && shared != null &&
            wordCount(last.text) + wordCount(section.text) <= MAX_WORDS
        ) {
            merged[merged.lastIndex] = Section(shared, last.text + "\n" + section.text)
        } else {
            merged += section
        }
    }

    return merged
}

/**
 * The headings two neighbouring sections share, if each sits at most one level below them, as
 * siblings or as a heading and its child. Otherwise null, as for different parts.
 */
private fun sharedHeadings(a: List<String>, b: List<String>): List<String>? {
    val shared = a.zip(b).takeWhile { (x, y) -> x == y }.map { it.first }
    return shared.takeIf { it.isNotEmpty() && it.size >= a.size - 1 && it.size >= b.size - 1 }
}

/** Cuts [text] at the given positions, dropping blank pieces. */
internal fun cut(text: String, positions: Sequence<Int>): List<String> =
    (sequenceOf(0) + positions + text.length)
        .zipWithNext { start, end -> text.substring(start, end) }
        .filter { it.isNotBlank() }
        .toList()

/** Cuts a sentence over [MAX_WORDS] words, such as a table, every [MAX_WORDS] words. */
private fun cutByWords(text: String): List<String> {
    val wordStarts = wordPattern.findAll(text).map { it.range.first }
    return cut(text, wordStarts.filterIndexed { index, _ -> index > 0 && index % MAX_WORDS == 0 })
}

internal fun wordCount(text: String) = wordPattern.findAll(text).count()

/**
 * Cuts text into overlapping chunks of at most [MAX_WORDS] words. Each chunk is an exact piece of
 * the text.
 */
internal fun chunkByWords(text: String): List<String> {
    val words = wordPattern.findAll(text).map { it.range }.toList()
    val chunks = mutableListOf<String>()
    var start = 0

    while (start < words.size) {
        val limit = minOf(start + MAX_WORDS, words.size)
        val end = if (limit == words.size) limit else sentenceEnd(text, words, start, limit)
        chunks += text.substring(words[start].first, words[end - 1].last + 1)

        if (end == words.size) break
        start = end - OVERLAP_WORDS
    }

    return chunks
}

/**
 * The last word index (exclusive) before [limit] that ends a sentence, or [limit] if there is none
 * nearby.
 */
private fun sentenceEnd(text: String, words: List<IntRange>, start: Int, limit: Int): Int {
    // Ending after the overlap keeps the next chunk starting later than this one.
    val earliest = maxOf(start + OVERLAP_WORDS + 1, limit - SENTENCE_END_LOOKBACK_WORDS)
    return (limit downTo earliest).firstOrNull { text[words[it - 1].last] == '.' } ?: limit
}
