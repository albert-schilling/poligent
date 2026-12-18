package de.poligent.assessment.relevance

import de.poligent.legislation.SearchHit
import java.util.UUID

/** The answer to a question with a Profile. */
data class RelevanceAssessment(
    /** Null is the "nothing found" answer: no passage is about the question. */
    val verdict: Verdict?,
    val reasoning: String,
    val citations: List<Citation>,
)

enum class Verdict { RELEVANT, POSSIBLY_RELEVANT, NOT_RELEVANT }

/** A quote from a Key document, checked against the passage it came from. */
data class Citation(
    val quote: String,
    val documentNumber: String,
    val pdfUrl: String?,
    val procedureIds: List<UUID>,
)

/** What the LLM must answer, as a JSON schema. Reasoning comes first, so it reasons before it decides. */
data class ModelAnswer(
    val reasoning: String,
    val citations: List<ModelCitation>,
    val nothingFound: Boolean,
    val verdict: Verdict,
)

data class ModelCitation(
    /** The passage's number in the prompt, from 1. */
    val passage: Int,
    val quote: String,
)

/**
 * Keeps only the quotes found in the passage they name. Without a citation, "relevant" becomes
 * "possibly relevant", as the glossary demands.
 */
fun ground(answer: ModelAnswer, passages: List<SearchHit>): RelevanceAssessment {
    if (answer.nothingFound) return RelevanceAssessment(null, answer.reasoning, emptyList())

    val citations = answer.citations.mapNotNull { citation ->
        passages
            .getOrNull(citation.passage - 1)
            ?.takeIf {
                citation.quote.isNotBlank() && normalize(citation.quote) in normalize(it.text)
            }
            ?.let { Citation(citation.quote, it.documentNumber, it.pdfUrl, it.procedureIds) }
    }
    val verdict = when {
        answer.verdict == Verdict.RELEVANT && citations.isEmpty() -> Verdict.POSSIBLY_RELEVANT
        else -> answer.verdict
    }

    return RelevanceAssessment(verdict, answer.reasoning, citations)
}

/**
 * Makes PDF text and a quote of it comparable: drops soft hyphens and hyphens before whitespace,
 * and collapses whitespace.
 */
private fun normalize(text: String) = text
    .replace("\u00AD", "")
    .replace(Regex("""-[\s\p{Z}]+"""), "")
    .replace(Regex("""[\s\p{Z}]+"""), " ")
    .trim()
