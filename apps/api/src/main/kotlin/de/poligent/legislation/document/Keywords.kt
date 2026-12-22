package de.poligent.legislation.document

/**
 * Everyday words and the legal terms Key documents use instead. A word counts if it starts with
 * the key: "Minijobs" counts for "minijob".
 */
private val legalTermsByWordStart = mapOf(
    "minijob" to listOf(
        "geringfügige Beschäftigung",
        "geringfügige Beschäftigungsverhältnisse",
        "geringfügig Beschäftigte",
    ),
    "midijob" to listOf("Übergangsbereich"),
    "rentner" to listOf("Regelaltersgrenze", "Altersrente"),
    "zeitarbeit" to listOf("Arbeitnehmerüberlassung", "Leiharbeitnehmer"),
    "leiharbeit" to listOf("Arbeitnehmerüberlassung", "Leiharbeitnehmer"),
    "azubi" to listOf("Auszubildende", "Berufsausbildung"),
    "werkstudent" to listOf("Studierende", "studentische Beschäftigte"),
    "homeoffice" to listOf("mobile Arbeit", "Telearbeit"),
    "überstunden" to listOf("Mehrarbeit"),
    "chef" to listOf("Arbeitgeber"),
    "bürgergeld" to listOf("Grundsicherung für Arbeitsuchende"),
    "selbstständig" to listOf("selbständig"),
    "schwerbehindert" to listOf("schwerbehinderte Menschen"),
)

private val wordPattern = Regex("""[\p{L}\d]+""")

/**
 * The legal terms for the question's everyday words, as a query for Postgres's
 * `websearch_to_tsquery`: any of them may match, each as a phrase. Empty when the question has
 * no such word. The question's own words stay out: common words like "Arbeitgeber" match
 * hundreds of chunks and push the right ones out of the fused ranking.
 */
internal fun keywordQuery(question: String): String = wordPattern.findAll(question)
    .flatMap { word ->
        legalTermsByWordStart.filterKeys { word.value.lowercase().startsWith(it) }.values
    }
    .flatten()
    .distinct()
    .joinToString(" or ") { "\"$it\"" }
