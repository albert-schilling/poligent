package de.poligent.legislation.effect

/** Printed papers may only be quoted briefly (GLOSSARY.md). */
internal const val MAX_PASSAGE_SENTENCES = 3

/** How strongly an Effect changes things for its Affected group, strongest first. */
enum class ImpactLevel { HIGH, MEDIUM, LOW }

/** One condition on a Profile attribute or on the age. The value is in its canonical form. */
data class Criterion(val attribute: String, val operator: Operator, val value: String)

/** An Effect with its checked Criteria and quotes copied from the Key document. */
data class Effect(
    /** The Affected group: all must hold. Never empty. */
    val criteria: Set<Criterion>,
    val isFullyMapped: Boolean,
    val addresseeQuote: String,
    val effect: String,
    val impactLevel: ImpactLevel,
    val citedPassage: String,
    /** The changed section of a law, as in "§ 14 TzBfG". Only used to find duplicates. */
    val provision: String?,
)

/**
 * Turns the LLM's answer about one part into Effects. An invalid Criterion is dropped, and its
 * Effect then isn't fully mapped, because the law addresses a narrower group than the Criteria left
 * say. The same goes for a Criterion without one on the attribute it depends on: a company size
 * alone matches employees and employers. An Effect is dropped if it has no valid Criterion or cites
 * sentences that don't exist.
 */
internal fun groundEffects(answer: ModelEffects, part: DocumentPart): List<Effect> =
    answer.effects.mapNotNull { effect ->
        val criteria = effect.criteria.map(::validCriterion)
        val validCriteria = criteria.filterNotNull().toSet()
        val passage = passage(effect.sentences, part.sentences)
        val addressee = addresseeQuote(effect, part.sentences)
        if (validCriteria.isEmpty() || passage == null || addressee == null) {
            return@mapNotNull null
        }

        Effect(
            criteria = validCriteria,
            isFullyMapped = effect.fullyMapped &&
                null !in criteria &&
                hasDependencies(validCriteria),
            addresseeQuote = addressee,
            effect = effect.effect.trim(),
            impactLevel = effect.impactLevel,
            citedPassage = passage,
            provision = effect.provision?.takeIf { it.any(Char::isLetterOrDigit) },
        )
    }

/**
 * Merges Effects that several [parts] of a document describe: those on the same group, equally
 * mapped, that change the same section of a law or read the same. Effects of one part are never
 * merged, because the LLM lists each change once per part. So the strongest of a part is a
 * duplicate of the strongest of another part, the second strongest of the second strongest, and
 * so on. Keeps the one with the highest Impact level, and of those the first.
 */
internal fun mergeDuplicates(parts: List<List<Effect>>): List<Effect> = parts
    .flatMap { part ->
        part.groupBy(::changeKey).flatMap { (key, effects) ->
            effects.sortedBy { it.impactLevel }.mapIndexed { rank, effect -> key to rank to effect }
        }
    }.groupBy({ it.first }, { it.second })
    .values
    .map { duplicates -> duplicates.minBy { it.impactLevel } }

/** What Effects of different parts must share to be the same change. */
private fun changeKey(effect: Effect) =
    Triple(effect.criteria, effect.isFullyMapped, comparable(effect.provision ?: effect.effect))

/**
 * Only the words and numbers, so "§14 TzBfG" and "§ 14 TzBfG" are the same, but "§§ 1, 4 TzBfG" is
 * another.
 */
private fun comparable(text: String) =
    text.lowercase().replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()

/** Whether every attribute that depends on another one comes with a Criterion on that one. */
private fun hasDependencies(criteria: Set<Criterion>): Boolean {
    val names = criteria.map { it.attribute }
    return criterionAttributes
        .filter { it.name in names }
        .all { it.dependsOn == null || it.dependsOn in names }
}

/** The Criterion in canonical form, or null if the attributes don't allow it. */
private fun validCriterion(criterion: ModelCriterion): Criterion? {
    val attribute = criterionAttributes.find { it.name == criterion.attribute } ?: return null
    val operator = criterion.operator
    if (operator !in attribute.type.operators) return null

    val value = criterion.value.trim()
    return when (attribute.type) {
        AttributeType.ENUM, AttributeType.ENUM_SET ->
            value.uppercase()
                .takeIf { it in attribute.values }
                ?.let { Criterion(attribute.name, operator, it) }

        AttributeType.BOOLEAN ->
            value.lowercase().toBooleanStrictOrNull()
                ?.let { if (operator == Operator.NEQ) !it else it }
                ?.let { Criterion(attribute.name, Operator.EQ, it.toString()) }

        AttributeType.NUMBER -> numberCriterion(attribute.name, operator, value)
    }
}

/**
 * All numbers are whole, so "over 10" is written as "at least 11": one form per meaning gives one
 * Affected group. Null for a limit no number can meet, such as "under 0".
 */
private fun numberCriterion(attribute: String, operator: Operator, value: String): Criterion? {
    val number = value.toIntOrNull()?.takeIf { it >= 0 } ?: return null
    return when (operator) {
        Operator.GT ->
            number.takeIf { it < Int.MAX_VALUE }
                ?.let { Criterion(attribute, Operator.GTE, "${it + 1}") }

        Operator.LT ->
            number.takeIf { it > 0 }
                ?.let { Criterion(attribute, Operator.LTE, "${it - 1}") }

        else -> Criterion(attribute, operator, "$number")
    }
}

/**
 * Copies the cited sentences: the first ones that follow each other, at most
 * [MAX_PASSAGE_SENTENCES]. Without gaps, the passage is one verbatim piece of the document.
 */
private fun passage(numbers: List<Int>, sentences: List<String>): String? {
    val existing = numbers.filter { it in 1..sentences.size }.distinct().sorted()
    val first = existing.firstOrNull() ?: return null

    return existing
        .filterIndexed { index, number -> number == first + index }
        .take(MAX_PASSAGE_SENTENCES)
        .joinToString(" ") { sentences[it - 1] }
}

/** The addressee's words if they are verbatim in the sentence the LLM names, else the sentence. */
private fun addresseeQuote(effect: ModelEffect, sentences: List<String>): String? {
    val sentence = sentences.getOrNull(effect.addresseeSentence - 1) ?: return null
    val words = effect.addressee.trim()
    return if (words.isNotEmpty() && words in sentence) words else sentence
}
