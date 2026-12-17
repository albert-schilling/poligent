package de.poligent.legislation.document

// A few hundred words fit the embedding model well and keep a hit specific enough to cite.
private const val MAX_WORDS = 300

// Chunks overlap, so a passage cut at a boundary is still whole in one of them.
private const val OVERLAP_WORDS = 50

// How far back from the size limit a chunk may end early, at the end of a sentence.
private const val SENTENCE_END_LOOKBACK_WORDS = 60

private val wordPattern = Regex("""\S+""")

/**
 * Cuts text into overlapping chunks of at most [MAX_WORDS] words. Each chunk is an exact piece of
 * the text.
 */
fun chunkText(text: String): List<String> {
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
