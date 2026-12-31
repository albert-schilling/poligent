package de.poligent.legislation.effect

import io.micrometer.observation.ObservationRegistry
import org.springframework.ai.chat.messages.SystemMessage
import org.springframework.ai.chat.messages.UserMessage
import org.springframework.ai.chat.metadata.FinishReasonCategory
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.converter.BeanOutputConverter
import org.springframework.ai.mistralai.MistralAiChatModel
import org.springframework.ai.mistralai.MistralAiChatOptions
import org.springframework.ai.mistralai.api.MistralAiApi
import org.springframework.ai.retry.NonTransientAiException
import org.springframework.ai.retry.TransientAiException
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder
import org.springframework.boot.http.client.HttpClientSettings
import org.springframework.core.retry.RetryPolicy
import org.springframework.core.retry.RetryTemplate
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.client.ClientHttpResponse
import org.springframework.stereotype.Component
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.ResponseErrorHandler
import org.springframework.web.client.RestClient
import tools.jackson.databind.json.JsonMapper
import java.net.URI

/**
 * Asks the LLM for the Effects in one part of a Key document.
 * It keeps its Mistral client to itself: a second [MistralAiChatModel] bean would switch off the
 * one Spring AI sets up for the chat.
 */
@Component
class EffectModel(
    private val properties: EffectExtractionProperties,
    restClientBuilder: RestClient.Builder,
    requestFactoryBuilder: ClientHttpRequestFactoryBuilder<*>,
    httpClientSettings: HttpClientSettings,
    observationRegistry: ObservationRegistry,
    json: JsonMapper,
) {
    private val converter = BeanOutputConverter(ModelEffects::class.java, json)

    /** From the schema without the attribute names: they belong to the attribute list's version. */
    internal val promptVersion = promptVersion(converter.jsonSchema, properties.maxPartWords)

    private val chatModel = MistralAiChatModel
        .builder()
        .mistralAiApi(
            MistralAiApi
                .builder()
                .baseUrl(properties.baseUrl)
                .apiKey(properties.apiKey)
                .restClientBuilder(
                    restClientBuilder.requestFactory(
                        requestFactoryBuilder.build(
                            httpClientSettings.withReadTimeout(properties.readTimeout),
                        ),
                    ),
                )
                .responseErrorHandler(retryableErrors)
                .build(),
        )
        .options(
            MistralAiChatOptions
                .builder()
                .model(properties.model)
                .temperature(0.0)
                .maxTokens(properties.maxTokens)
                .outputSchema(json.writeValueAsString(schema()))
                .build(),
        )
        .retryTemplate(
            RetryTemplate(
                RetryPolicy
                    .builder()
                    .maxRetries(properties.maxRetries)
                    .includes(TransientAiException::class.java, ResourceAccessException::class.java)
                    .delay(properties.retryDelay)
                    .multiplier(2.0)
                    .build(),
            ),
        )
        .observationRegistry(observationRegistry)
        .build()

    /** Fails if the answer is cut off or isn't complete JSON. Its token usage counts anyway. */
    internal fun effects(
        document: KeyDocument,
        part: DocumentPart,
        number: Int,
        count: Int,
    ): ModelEffects {
        val response = chatModel.call(
            Prompt(
                SystemMessage(systemPrompt),
                UserMessage(userPrompt(document, part, number, count)),
            ),
        )
        val answer = response.result ?: error("The LLM returned no answer")
        val finish = answer.metadata
        check(finish.finishReasonCategory == FinishReasonCategory.COMPLETED) {
            "The LLM stopped early: ${finish.finishReason}"
        }

        return converter.convert(answer.output.text.orEmpty())
    }

    /** The answer's JSON schema, which only allows the attributes a Criterion can check. */
    private fun schema(): Map<String, Any> {
        val schema = converter.jsonSchemaMap
        val attribute = listOf(
            "properties",
            "effects",
            "items",
            "properties",
            "criteria",
            "items",
            "properties",
            "attribute",
        ).fold(schema) { node, key ->
            @Suppress("UNCHECKED_CAST")
            node[key] as MutableMap<String, Any>
        }
        attribute["enum"] = criterionAttributes.map { it.name }
        return schema
    }
}

/** 429 and server errors may pass, so they are retried. By default, 429 isn't. */
@Suppress("DEPRECATION") // Spring AI's Mistral client only takes this deprecated interface.
private val retryableErrors = object : ResponseErrorHandler {
    override fun hasError(response: ClientHttpResponse) = response.statusCode.isError

    override fun handleError(url: URI, method: HttpMethod, response: ClientHttpResponse) {
        val status = response.statusCode
        val message = "HTTP ${status.value()} - ${response.body.readAllBytes().decodeToString()}"
        val isRetryable = status == HttpStatus.TOO_MANY_REQUESTS || status.is5xxServerError
        throw if (isRetryable) TransientAiException(message) else NonTransientAiException(message)
    }
}
