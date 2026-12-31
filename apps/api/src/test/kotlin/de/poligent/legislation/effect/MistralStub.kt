package de.poligent.legislation.effect

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import tools.jackson.databind.json.JsonMapper

const val CHAT_PATH = "/v1/chat/completions"

/** One Effect on employees, shown by the part's first sentence. */
const val EMPLOYEE_EFFECT = """
    {
      "addresseeSentence": 1,
      "addressee": "Arbeitnehmer",
      "criteria": [
        { "attribute": "employment", "operator": "CONTAINS", "value": "EMPLOYEE" },
        { "attribute": "age", "operator": "LT", "value": "18" }
      ],
      "fullyMapped": true,
      "sentences": [1],
      "provision": null,
      "effect": "Der Mindestlohn steigt.",
      "impactLevel": "HIGH"
    }
"""

/** Mistral's answer with these Effects, each as JSON. */
fun mistralAnswer(
    vararg effects: String,
    finishReason: String = "stop",
): ResponseDefinitionBuilder = okJson(
    JsonMapper().writeValueAsString(
        mapOf(
            "id" to "1",
            "object" to "chat.completion",
            "created" to 1765900000,
            "model" to "mistral-large-4-0",
            "choices" to listOf(
                mapOf(
                    "index" to 0,
                    "finish_reason" to finishReason,
                    "message" to mapOf(
                        "role" to "assistant",
                        "content" to """{"effects": [${effects.joinToString()}]}""",
                    ),
                ),
            ),
            "usage" to mapOf(
                "prompt_tokens" to 4000,
                "completion_tokens" to 300,
                "total_tokens" to 4300,
            ),
        ),
    ),
)
