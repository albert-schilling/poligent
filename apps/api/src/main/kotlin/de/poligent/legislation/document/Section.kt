package de.poligent.legislation.document

/** A piece of a Key document under one heading, with the headings above it, outermost first. */
internal data class Section(val headingPath: List<String>, val text: String)

/** A heading line of a Key document. */
private class Heading(
    /** How deep it sits: 0 for parts such as "Begründung", 1 for "A." or "Artikel", and so on. */
    val depth: Int,
    /** Its text in the heading path: "Artikel 1 (Änderung des Asylgesetzes)". */
    val label: String,
    /**
     * How many lines of the text it takes: 2 with its title on the next line ("Artikel 1",
     * "Änderung des Asylgesetzes"), 0 for "Vorblatt" and "Gesetzestext", which have no line.
     */
    val lineCount: Int = 1,
    /** "Artikel 1" or "§ 61": if the Vorblatt is still open, the law text starts here. */
    val isLawText: Boolean = false,
    /**
     * "„§ 61" in an amendment, which quotes the new wording of a paragraph. It ends where its
     * quote ends, so the next amendment ("2. § 62 wird aufgehoben.") is outside it again.
     */
    val isQuoted: Boolean = false,
    /**
     * For "Zu Nummer 2" in the Begründung: which of [explainedUnits] it explains. It replaces an
     * open heading of the same unit and nests below the others.
     */
    val unit: Int? = null,
)

/**
 * Parts of a Printed paper, each with its own headings A., B., I., II. and so on. The cover sheet
 * and the law text have no heading of their own in the text.
 */
private val coverSheet = Heading(0, "Vorblatt", lineCount = 0)
private val lawText = Heading(0, "Gesetzestext", lineCount = 0)
private val part = Regex(
    """Begründung|Beschlussempfehlung|Gegenäußerung der Bundesregierung|""" +
        """Stellungnahme (des Bundesrates|des Nationalen Normenkontrollrates|""" +
        """der Bundesregierung).*|Bericht de[rs] Abgeordnete.*""",
)

/** "Anlage 2" with its title on the next line. Without one, it is a page header. */
private val attachment = Regex("""Anlage \d+""")

/** "A. Problem und Ziel" on the cover sheet, "B. Besonderer Teil" in the Begründung. */
private val letter = Regex("""[A-H]\. \p{Lu}.*""")

/** "E.1 Erfüllungsaufwand für Bürgerinnen und Bürger". */
private val letterNumber = Regex("""[A-H]\.\d+ \p{Lu}.*""")

/** "II. Wesentlicher Inhalt des Entwurfs". */
private val roman = Regex("""[IVX]+\. \p{Lu}.*""")

/** The law text: "Artikel 1" and "§ 61", each with its title on the next line. */
private val article = Regex("""Artikel \d+[a-z]?""")
private val paragraph = Regex("""„?§ ?\d+[a-z]?""")

/**
 * The Begründung explains the law text unit by unit: "Zu Artikel 1", "Zu Nummer 2 (§ 61 AsylG-E)",
 * "Zu den Buchstaben b und c". Bills nest them in different orders: "Zu Satz 1" can sit below
 * "Zu Nummer 1" or above it. So such a heading replaces an open one of the same unit, or else
 * nests below the open ones.
 */
private val explainedUnits = listOf(
    LawUnit("Teil", "Teilen"),
    LawUnit("Abschnitt", "Abschnitten"),
    LawUnit("Artikel", "Artikeln"),
    LawUnit("§", "§§"),
    LawUnit("Absatz", "Absätzen"),
    LawUnit("Satz", "Sätzen"),
    LawUnit("Nummer", "Nummern"),
    LawUnit("Ziffer", "Ziffern"),
    LawUnit("Buchstabe", "Buchstaben"),
    LawUnit("Doppelbuchstabe", "Doppelbuchstaben"),
    LawUnit("Dreifachbuchstabe", "Dreifachbuchstaben"),
)

/** A unit of law text, named in the singular ("Zu Satz 1") or plural ("Zu den Sätzen 1 und 2"). */
private class LawUnit(val singular: String, val plural: String)
private const val EXPLANATION_DEPTH = 3

/** The letter of a Buchstabe: "a", "aa" or "aaa". */
private val letterLabel = Regex("""([a-z])\1{0,2}""")

/** "Zu Teil", "Zu Abschnitt" and "Zu Artikel" close every open explanation of a smaller unit. */
private const val LARGEST_EXPLAINED_UNIT = 2

/**
 * Cuts a Key document at its headings: the cover sheet (A. to F.), the law text (Artikel, §) and
 * the Begründung (A., I., "Zu Artikel", "Zu Nummer"). Each section's text starts with its heading.
 */
internal fun sections(text: String): List<Section> {
    val lines = text.split("\n")
    val open = mutableListOf(coverSheet)
    val sections = mutableListOf<Section>()
    var start = 0
    var bodyStart = 0
    var index = 0

    /** Ends the open section before line [end]. */
    fun emit(end: Int) {
        sections += Section(open.map { it.label }, lines.subList(start, end).joinToString("\n"))
        start = end
    }

    while (index < lines.size) {
        val heading = headingAt(lines, index)
        if (heading == null) {
            index++
            // The amendment goes on after the quoted paragraph: "2. § 62 wird aufgehoben."
            if (open.last().isQuoted && endsQuote(lines[index - 1])) {
                emit(index)
                open.removeLast()
                bodyStart = index
            }
            continue
        }

        // A heading right below another one starts the same section: "Begründung", "A. …".
        if (lines.subList(bodyStart, index).any { it.isNotBlank() }) emit(index)
        if (heading.isLawText && open.first() == coverSheet) open[0] = lawText
        open.subList(position(open, heading), open.size).clear()
        open += heading
        index += heading.lineCount
        bodyStart = index
    }
    emit(lines.size)

    return sections.filter { it.text.isNotBlank() }
}

/** Where [heading] goes in the open headings: it closes that one and all below it. */
private fun position(open: List<Heading>, heading: Heading): Int {
    val closed = open.indexOfFirst { it.isClosedBy(heading) }
    return if (closed >= 0) closed else open.size
}

private fun Heading.isClosedBy(next: Heading): Boolean = when {
    next.unit == null -> depth >= next.depth
    unit == null -> false
    unit == next.unit -> true
    else -> next.unit <= LARGEST_EXPLAINED_UNIT && unit > next.unit
}

private fun headingAt(lines: List<String>, index: Int): Heading? {
    val line = lines[index].trim()
    if (line.isEmpty()) return null

    return when {
        line.matches(part) -> Heading(0, line)
        line.matches(attachment) -> attachment(line, lines, index)
        line.matches(letter) -> Heading(1, line)
        line.matches(letterNumber) || line.matches(roman) -> Heading(2, line)
        line.matches(article) -> titled(1, line, lines, index)
        line.matches(paragraph) -> titled(2, line, lines, index)
        line.startsWith("Zu ") -> explanation(line, lines, index)
        else -> null
    }
}

/**
 * A heading with its title on the next line: "Artikel 1 (Änderung des Asylgesetzes)". Titles end in
 * a noun, a number or a bracket. Running text often ends a line in another word: "Der französische
 * und der englische".
 */
private fun titled(depth: Int, line: String, lines: List<String>, index: Int): Heading {
    val title = titleAt(lines, index + 1)?.takeIf {
        val lastWord = it.substringAfterLast(" ")
        headingAt(lines, index + 1) == null &&
            (lastWord[0].isUpperCase() || lastWord.last().isDigit() || lastWord.last() == ')')
    }
    val name = line.removePrefix("„")
    val isQuoted = line.startsWith("„")
    return if (title == null) {
        Heading(depth, name, isLawText = true, isQuoted = isQuoted)
    } else {
        Heading(depth, "$name ($title)", lineCount = 2, isLawText = true, isQuoted = isQuoted)
    }
}

/** "Anlage 2 (Stellungnahme des Bundesrates)", or null if no title follows. */
private fun attachment(line: String, lines: List<String>, index: Int): Heading? {
    val title = titleAt(lines, index + 1) ?: return null
    return Heading(0, "$line ($title)", lineCount = 2)
}

private fun endsQuote(line: String) = line.trimEnd().trimEnd('.', ',', ';').endsWith('“')

private fun titleAt(lines: List<String>, index: Int): String? {
    val title = lines.getOrNull(index)?.trim().orEmpty()
    val isTitle = title.isNotEmpty() &&
        title[0].isUpperCase() &&
        title.last() !in ".,;:"
    return title.takeIf { isTitle }
}

/** "Zu Nummer 2 (§ 61 AsylG-E)", joined with the next line if its bracket closes there. */
private fun explanation(line: String, lines: List<String>, index: Int): Heading? {
    // A sentence such as "Zu Teilen wird die Regelung übernommen." is running text.
    if (line.endsWith(".")) return null
    val words = line.split(" ")
    val (name, isPlural) = when (words[1]) {
        "den" -> words.getOrNull(2) to true
        "§§" -> "§§" to true
        else -> words[1] to false
    }
    val rank = explainedUnits.indexOfFirst { name == if (isPlural) it.plural else it.singular }
    if (rank < 0) return null

    // "Zu Nummer 2.6: Des Weiteren …" has text after its label.
    val label = line.substringBefore(": ")
    val opensBracket = label.count { it == '(' } > label.count { it == ')' }
    // A label ends in its number or letter, or a bracket: "Zu den Buchstaben b und c". A wrapped
    // sentence ends in another word: "Zu den Nummern 1 und 2 wird auf die Begründung".
    val lastWord = label.substringAfterLast(" ")
    val endsLikeLabel =
        lastWord.any { it.isDigit() } || lastWord.matches(letterLabel) || label.endsWith(")")
    if (!opensBracket && !endsLikeLabel) return null

    val next = lines.getOrNull(index + 1)?.trim().orEmpty()
    return if (opensBracket && next.isNotEmpty()) {
        Heading(EXPLANATION_DEPTH, "$label $next", lineCount = 2, unit = rank)
    } else {
        Heading(EXPLANATION_DEPTH, label, unit = rank)
    }
}
