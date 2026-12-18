package de.poligent.legislation.document

/** A full stop, question or exclamation mark, then space and what can start a German sentence. */
private val possibleEnd = Regex("""[.!?][)"“”']*[\s\p{Z}]+(?=[\p{Lu}„§(])""")

/** A hyphen at a line end inside a word, as in "Mindest-⏎lohn". */
private val lineEndHyphen = Regex("""(\p{L})-[ \t\p{Z}]*\R[\s\p{Z}]*(?=\p{Ll})""")

private val whitespace = Regex("""[\s\p{Z}]+""")

/** Words after a line-end hyphen that show the hyphen is part of the text: "Teilzeit- und". */
private val wordsAfterKeptHyphen = setOf("und", "oder", "bzw", "sowie")

/** Words before a full stop that doesn't end the sentence. Single letters count too: "z. B.". */
private val abbreviations = setOf(
    "Abs", "Anl", "Anm", "Art", "BGBl", "bspw", "Buchst", "bzw", "ca", "Dr", "einschl", "evtl",
    "ff", "gem", "ggf", "inkl", "insb", "Kap", "lit", "Mio", "Mrd", "Nr", "Nrn", "Prof", "Rn",
    "sog", "usw", "vgl", "Ziff", "zzgl",
)

/** Words after a number and a full stop that make the number an ordinal: "28. Mai". */
private val wordsAfterOrdinal = setOf(
    "Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober",
    "November", "Dezember", "Abschnitt", "Buch", "Kapitel", "Lebensjahr", "Lesung", "Wahlperiode",
)

/**
 * Cuts German text into sentences: joins words hyphenated at line ends and collapses whitespace.
 * A chunk can start or end in the middle of a sentence, so its first and last sentence may be cut.
 */
fun splitSentences(text: String): List<String> {
    val clean = joinLineEndHyphens(text.replace("\u00AD", ""))
    val ends = possibleEnd
        .findAll(clean)
        .filter { endsSentence(clean, it.range.first) }
        .map { it.range.last + 1 }

    return (sequenceOf(0) + ends + clean.length)
        .zipWithNext { start, end -> clean.substring(start, end).replace(whitespace, " ").trim() }
        .filter { it.isNotEmpty() }
        .toList()
}

private fun joinLineEndHyphens(text: String) = lineEndHyphen.replace(text) { match ->
    val nextWord = text.substring(match.range.last + 1).takeWhile { it.isLetter() }
    if (nextWord in wordsAfterKeptHyphen) match.value else match.groupValues[1]
}

/** Whether the mark at [index] ends a sentence, rather than an abbreviation or an ordinal. */
private fun endsSentence(text: String, index: Int): Boolean {
    if (text[index] != '.') return true

    // "z.B" gives "B", "o. g" gives "g", "(sog" gives "sog".
    val word = text.substring(0, index).takeLastWhile { it.isLetterOrDigit() }
    val nextWord = text.substring(index + 1).trimStart().takeWhile { it.isLetter() }

    return when {
        word.length == 1 && word[0].isLetter() -> false
        word in abbreviations -> false
        word.isNotEmpty() && word.all { it.isDigit() } && nextWord in wordsAfterOrdinal -> false
        else -> true
    }
}
