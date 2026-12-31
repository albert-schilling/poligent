package de.poligent.legislation.effect

import org.springframework.ai.mistralai.api.MistralAiApi.ChatCompletionRequest.ReasoningEffort
import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

/** The Mistral client of the Effect extraction, apart from the chat's. */
@ConfigurationProperties("legislation.effect-extraction")
data class EffectExtractionProperties(
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    /** Null leaves it to the model. */
    val reasoningEffort: ReasoningEffort?,
    /** Reasoning counts too. */
    val maxTokens: Int,
    val readTimeout: Duration,
    val maxRetries: Long,
    /** Before the first retry. It doubles with each one. */
    val retryDelay: Duration,
    /** How much of a Key document the LLM reads in one call. */
    val maxPartWords: Int,
)
