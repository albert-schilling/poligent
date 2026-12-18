package de.poligent.legislation.document

/** A full stop, question or exclamation mark, then space and what can start a German sentence. */
private val possibleEnd = Regex("""[.!?][)"“”']*[\s\p{Z}]+(?=[\p{Lu}„§(])""")

/**
 * A line that starts a numbered paragraph or a list item, such as "(2) Der", "1. das" or "a) die",
 * and the first word after the number.
 */
private val itemStart =
    Regex("""\R[ \t\p{Z}]*(?=(\(\d+[a-z]?\)|\d{1,3}[a-z]?\.|[a-z]{1,3}\))[ \t\p{Z}]+(\p{L}*))""")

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
 * Each list item counts as a sentence of its own, so a quote of a few sentences stays short.
 * A chunk can start or end in the middle of a sentence, so its first and last sentence may be cut.
 */
fun splitSentences(text: String): List<String> {
    val clean = joinLineEndHyphens(text.replace("\u00AD", ""))
    val bounds = buildList {
        add(0)
        addAll(sentenceStarts(clean))
        add(clean.length)
    }

    return bounds
        .zipWithNext { start, end -> clean.substring(start, end).replace(whitespace, " ").trim() }
        .filter { it.isNotEmpty() }
}

/** Where sentences start in [text], after the first one. Leaves the text as it is. */
internal fun sentenceStarts(text: String): List<Int> {
    val items = itemStarts(text)
    val afterEnds = possibleEnd
        .findAll(text)
        .filter { endsSentence(text, it.range.first, items) }
        .map { it.range.last + 1 }

    return (afterEnds + items).filter { it in 1..<text.length }.distinct().sorted().toList()
}

/**
 * Where numbered paragraphs and list items start. A number at a line start is a list item only if
 * it is 1 or follows the item before: in "§ 5 Absatz⏎2. Die Regelung endet." it ends a reference.
 */
private fun itemStarts(text: String): List<Int> {
    var previousNumber = 0
    return itemStart
        .findAll(text)
        .filter { it.groupValues[2] !in wordsAfterOrdinal }
        .filter { match ->
            // "(2)", "1a." and "a)" always start an item.
            val number = match.groupValues[1].removeSuffix(".").toIntOrNull() ?: return@filter true
            val isNext = number == 1 || number == previousNumber + 1
            if (isNext) previousNumber = number
            isNext
        }
        .map { it.range.last + 1 }
        .toList()
}

private fun joinLineEndHyphens(text: String) = lineEndHyphen.replace(text) { match ->
    val nextWord = text.substring(match.range.last + 1).takeWhile { it.isLetter() }
    if (nextWord in wordsAfterKeptHyphen) match.value else match.groupValues[1]
}

/**
 * Whether the mark at [index] ends a sentence, rather than an abbreviation, an ordinal or the
 * number of a list item at [items].
 */
private fun endsSentence(text: String, index: Int, items: List<Int>): Boolean {
    if (text[index] != '.') return true

    // "z.B" gives "B", "o. g" gives "g", "(sog" gives "sog".
    val word = text.substring(0, index).takeLastWhile { it.isLetterOrDigit() }
    val nextWord = text.substring(index + 1).trimStart().takeWhile { it.isLetter() }

    return when {
        word.length == 1 && word[0].isLetter() -> false
        word in abbreviations -> false
        word.isNotEmpty() && word.all { it.isDigit() } && nextWord in wordsAfterOrdinal -> false
        index - word.length in items -> false
        else -> true
    }
}
