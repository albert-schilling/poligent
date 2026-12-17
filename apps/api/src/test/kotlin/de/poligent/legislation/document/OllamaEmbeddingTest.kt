package de.poligent.legislation.document

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.equalToJson
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration
import de.poligent.EMBEDDING_DIMENSIONS
import de.poligent.TestcontainersConfiguration
import io.micrometer.core.instrument.MeterRegistry
import org.junit.jupiter.api.Test
import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.wiremock.spring.ConfigureWireMock
import org.wiremock.spring.EnableWireMock
import org.wiremock.spring.InjectWireMock
import org.wiremock.spring.WireMockConfigurationCustomizer
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Checks our Ollama settings and that every embedding call is measured. Other tests use a fake
// model.
@SpringBootTest
@EnableWireMock(
    ConfigureWireMock(
        baseUrlProperties = ["spring.ai.ollama.base-url"],
        configurationCustomizers = [Http1Only::class],
    ),
)
@Import(TestcontainersConfiguration::class)
class OllamaEmbeddingTest(
    private val embeddingModel: EmbeddingModel,
    private val meters: MeterRegistry,
) {
    @InjectWireMock
    private lateinit var wireMock: WireMockServer

    @Test
    fun `asks for the configured model and records duration and tokens`() {
        wireMock.stubFor(post(urlPathEqualTo("/api/embed")).willReturn(okJson(EMBEDDING_RESPONSE)))

        val response = embeddingModel.embedForResponse(listOf("Tariflohn"))

        assertEquals(EMBEDDING_DIMENSIONS, response.result.output.size)
        // Search only compares chunks of the model the response names, so it must name the
        // configured one.
        assertEquals("snowflake-arctic-embed2", response.metadata.model)
        wireMock.verify(
            postRequestedFor(urlPathEqualTo("/api/embed")).withRequestBody(
                equalToJson(
                    """{"model": "snowflake-arctic-embed2", "input": ["Tariflohn"]}""",
                    true,
                    true,
                ),
            ),
        )
        assertTrue(meters.find("gen_ai.client.operation").timers().any { it.count() > 0 })
        assertEquals(
            7.0,
            meters
                .find("gen_ai.client.token.usage")
                .tag("gen_ai.token.type", "input")
                .counter()
                ?.count(),
        )
    }
}

/**
 * Java's HTTP client asks to upgrade plain HTTP to HTTP/2, and WireMock then loses the request
 * body.
 * Ollama ignores the upgrade and answers with HTTP/1.1, so WireMock does the same here.
 */
class Http1Only : WireMockConfigurationCustomizer {
    override fun customize(configuration: WireMockConfiguration, options: ConfigureWireMock) {
        configuration.http2PlainDisabled(true)
    }
}

private val EMBEDDING_RESPONSE =
    """
    {
      "model": "snowflake-arctic-embed2",
      "embeddings": [[${List(EMBEDDING_DIMENSIONS) { "0.01" }.joinToString(",")}]],
      "total_duration": 1000000,
      "load_duration": 100000,
      "prompt_eval_count": 7
    }
    """
