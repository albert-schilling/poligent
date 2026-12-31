package de.poligent.assessment.relevance

import de.poligent.legislation.KeyDocumentApi
import de.poligent.legislation.Profile
import de.poligent.legislation.SearchHit
import org.springframework.ai.chat.client.AdvisorParams
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.entity
import org.springframework.stereotype.Service
import tools.jackson.databind.json.JsonMapper

/** Passages per question. The retrieval eval found more of the right ones at 10 than at 5. */
private const val PASSAGE_COUNT = 10

@Service
class RelevanceAssessmentService(
    private val keyDocuments: KeyDocumentApi,
    chatClientBuilder: ChatClient.Builder,
    private val json: JsonMapper,
) {
    private val chatClient = chatClientBuilder.build()

    fun assess(question: String, profile: Profile): RelevanceAssessment {
        val passages = keyDocuments.search(question, PASSAGE_COUNT)
        if (passages.isEmpty()) {
            return RelevanceAssessment(null, "No Key document has been loaded yet.", emptyList())
        }

        val answer = chatClient
            .prompt()
            // Mistral then must answer in the JSON schema of ModelAnswer.
            .advisors(AdvisorParams.ENABLE_NATIVE_STRUCTURED_OUTPUT)
            .system(SYSTEM_PROMPT)
            .user(userPrompt(question, profile, passages))
            .call()
            .entity<ModelAnswer>()

        return ground(answer, passages)
    }

    private fun userPrompt(question: String, profile: Profile, passages: List<SearchHit>) =
        buildString {
            appendLine("Profile:")
            appendLine(json.writeValueAsString(profile))
            appendLine()
            appendLine("Question:")
            appendLine(question)
            passages.forEachIndexed { index, passage ->
                appendLine()
                val headings = if (passage.headingPath.isEmpty()) "" else ", ${passage.headingPath}"
                appendLine(
                    "Passage ${index + 1} (Printed paper ${passage.documentNumber}$headings):",
                )
                passage.sentences.forEachIndexed { number, sentence ->
                    appendLine("[${number + 1}] $sentence")
                }
            }
        }
}

private val SYSTEM_PROMPT =
    """
    You check whether German labor-law bills may affect a person. You get the person's Profile,
    their question, and numbered passages from Printed papers of Parliament, each with the headings
    above it.

    - Use only the passages, not what you know about these laws from elsewhere.
    - If no passage is about the question, set nothingFound to true.
    - Otherwise give a verdict for this person:
      - RELEVANT: the bill addresses someone with this Profile and question.
      - NOT_RELEVANT: the bill is about another group, or explicitly excludes this one.
      - POSSIBLY_RELEVANT: it depends on a fact that neither the Profile nor the question settles.
    - The verdict is about whether the bill would affect the person, not whether it will pass.
      Count only effects in the person's current or next stage of life.
    - In the Profile, null or an empty list means unknown. Don't assume a value.
    - RELEVANT needs a passage that covers the person's situation. If the passages don't say
      whether their kind of work or status is covered, say POSSIBLY_RELEVANT.
    - Each passage is cut into numbered sentences. Cite the sentences the verdict rests on: the
      passage number and the numbers of one to $MAX_SENTENCES sentences in it.
    - Write the reasoning in the language of the question, in two to four sentences.
    """.trimIndent()
