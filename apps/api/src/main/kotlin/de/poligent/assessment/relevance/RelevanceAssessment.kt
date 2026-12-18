package de.poligent.assessment.relevance

import de.poligent.legislation.SearchHit
import java.util.UUID

/** Printed papers may only be quoted briefly (GLOSSARY.md). */
internal const val MAX_SENTENCES = 3

/** The answer to a question with a Profile. */
data class RelevanceAssessment(
    /** Null is the "nothing found" answer: no passage is about the question. */
    val verdict: Verdict?,
    val reasoning: String,
    val citations: List<Citation>,
)

enum class Verdict { RELEVANT, POSSIBLY_RELEVANT, NOT_RELEVANT }

/** Sentences of a Key document, copied from the passage the LLM named. */
data class Citation(
    val quote: String,
    val documentNumber: String,
    val pdfUrl: String?,
    val procedureIds: List<UUID>,
)

/**
 * What the LLM must answer, as a JSON schema.
 * Reasoning comes first, so it reasons before it decides.
 */
data class ModelAnswer(
    val reasoning: String,
    val citations: List<ModelCitation>,
    val nothingFound: Boolean,
    val verdict: Verdict,
)

data class ModelCitation(
    /** The passage's number in the prompt, from 1. */
    val passage: Int,
    /** The sentences' numbers within the passage, from 1. */
    val sentences: List<Int>,
)

/**
 * Copies the sentences the citations name, one quote per passage: the first [MAX_SENTENCES]
 * named, in text order, with "…" where it skips some.
 * Numbers that don't exist are dropped.
 * Without a citation, "relevant" becomes "possibly relevant", as the glossary demands.
 */
fun ground(answer: ModelAnswer, passages: List<SearchHit>): RelevanceAssessment {
    if (answer.nothingFound) return RelevanceAssessment(null, answer.reasoning, emptyList())

    val sentencesPerPassage = answer.citations.groupBy({ it.passage }, { it.sentences })
    val citations = sentencesPerPassage.mapNotNull { (passageNumber, sentenceLists) ->
        val passage = passages.getOrNull(passageNumber - 1) ?: return@mapNotNull null
        val sentenceNumbers = sentenceLists
            .flatten()
            .distinct()
            .filter { it in 1..passage.sentences.size }
            .take(MAX_SENTENCES)
            .sorted()
        if (sentenceNumbers.isEmpty()) return@mapNotNull null

        Citation(
            quote(passage, sentenceNumbers),
            passage.documentNumber,
            passage.pdfUrl,
            passage.procedureIds,
        )
    }
    val verdict = when {
        answer.verdict == Verdict.RELEVANT && citations.isEmpty() -> Verdict.POSSIBLY_RELEVANT
        else -> answer.verdict
    }

    return RelevanceAssessment(verdict, answer.reasoning, citations)
}

/** The sentences joined, with "…" between ones that aren't next to each other. */
private fun quote(passage: SearchHit, numbers: List<Int>) = buildString {
    numbers.forEachIndexed { i, number ->
        if (i > 0) append(if (number == numbers[i - 1] + 1) " " else " … ")
        append(passage.sentences[number - 1])
    }
}
