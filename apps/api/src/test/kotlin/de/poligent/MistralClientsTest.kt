package de.poligent

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import de.poligent.legislation.EffectApi
import de.poligent.legislation.EffectExtractionResult
import de.poligent.legislation.KeyDocumentApi
import de.poligent.legislation.LegislationApi
import de.poligent.legislation.Source
import de.poligent.legislation.bill
import de.poligent.legislation.effect.CHAT_PATH
import de.poligent.legislation.effect.EffectExtractionProperties
import de.poligent.legislation.effect.mistralAnswer
import de.poligent.legislation.procedure
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.model.mistralai.autoconfigure.MistralAiChatProperties
import org.springframework.boot.http.client.HttpClientSettings
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.client.ResourceAccessException
import org.wiremock.spring.ConfigureWireMock
import org.wiremock.spring.EnableWireMock
import org.wiremock.spring.InjectWireMock
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The settings the app runs with: the Effect extraction must leave the chat's client as it is. */
@SpringBootTest
@Import(TestcontainersConfiguration::class)
class MistralClientSettingsTest(
    private val chatModels: List<ChatModel>,
    private val chat: MistralAiChatProperties,
    private val extraction: EffectExtractionProperties,
    private val httpClients: HttpClientSettings,
) {
    @Test
    fun `the chat keeps its model, EU endpoint and timeout`() {
        assertEquals("mistral-medium-2604", chatModels.single().options.model)
        assertEquals("https://api.eu.mistral.ai", chat.baseUrl)
        assertEquals(Duration.ofSeconds(30), httpClients.readTimeout())
    }

    @Test
    fun `the Effect extraction has its own model and timeout on the EU endpoint`() {
        assertEquals("mistral-large-4-0", extraction.model)
        assertEquals("https://api.eu.mistral.ai", extraction.baseUrl)
        assertEquals(Duration.ofMinutes(10), extraction.readTimeout)
    }
}

/** Each client uses its own timeout: here, only the Effect extraction waits for a slow answer. */
@SpringBootTest(
    properties = [
        "spring.http.clients.read-timeout=200ms",
        "spring.ai.retry.max-attempts=0",
        "legislation.effect-extraction.read-timeout=20s",
    ],
)
@EnableWireMock(
    ConfigureWireMock(
        // The extraction's base URL follows the chat's.
        baseUrlProperties = ["spring.ai.mistralai.chat.base-url"],
        configurationCustomizers = [Http1Only::class],
    ),
)
@Import(TestcontainersConfiguration::class, FakeEmbeddingConfiguration::class)
@Transactional
class MistralClientTimeoutTest(
    private val chatModel: ChatModel,
    private val legislation: LegislationApi,
    private val keyDocuments: KeyDocumentApi,
    private val effects: EffectApi,
) {
    @InjectWireMock
    private lateinit var wireMock: WireMockServer

    @Test
    fun `only the chat gives up on a slow answer`() {
        wireMock.stubFor(
            post(urlPathEqualTo(CHAT_PATH)).willReturn(mistralAnswer().withFixedDelay(1000)),
        )
        legislation.save(procedure("1", bill("bill-1", "21/1")))
        keyDocuments.saveText(Source.DIP, "bill-1", "Der Mindestlohn steigt.")

        assertEquals(EffectExtractionResult(1, 0), effects.extractMissingEffects())
        assertFailsWith<ResourceAccessException> { chatModel.call("Steigt der Mindestlohn?") }
    }
}
