package de.poligent.assessment.relevance

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.containing
import com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import de.poligent.Http1Only
import de.poligent.TestcontainersConfiguration
import de.poligent.legislation.KeyDocumentApi
import de.poligent.legislation.SearchHit
import de.poligent.legislation.Source
import io.micrometer.core.instrument.MeterRegistry
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import org.wiremock.spring.ConfigureWireMock
import org.wiremock.spring.EnableWireMock
import org.wiremock.spring.InjectWireMock
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Runs our Mistral settings against WireMock, and finds passages through a stub of legislation's
// search.
@SpringBootTest
@AutoConfigureMockMvc
@EnableWireMock(
    ConfigureWireMock(
        baseUrlProperties = ["spring.ai.mistralai.chat.base-url"],
        configurationCustomizers = [Http1Only::class],
    ),
)
@Import(TestcontainersConfiguration::class, RelevanceAssessmentTest.Config::class)
class RelevanceAssessmentTest(
    private val mockMvc: MockMvc,
    private val keyDocuments: StubKeyDocuments,
    private val meters: MeterRegistry,
) {
    @InjectWireMock
    private lateinit var wireMock: WireMockServer

    @Test
    fun `answers with a Verdict and the quotes found in the passages`() {
        keyDocuments.hits = listOf(PASSAGE)
        wireMock.stubFor(post(urlPathEqualTo(CHAT_PATH)).willReturn(okJson(MISTRAL_RESPONSE)))

        mockMvc.post("/api/assessments") {
            contentType = MediaType.APPLICATION_JSON
            content = REQUEST
        }.andExpect {
            status { isOk() }
            jsonPath("$.verdict") { value("RELEVANT") }
            jsonPath("$.citations.length()") { value(1) }
            jsonPath("$.citations[0].documentNumber") { value("21/2673") }
            jsonPath("$.citations[0].procedureIds[0]") { value(PROCEDURE_ID.toString()) }
        }

        wireMock.verify(
            postRequestedFor(urlPathEqualTo(CHAT_PATH))
                .withRequestBody(matchingJsonPath("$.model", containing("mistral-medium-2604")))
                .withRequestBody(
                    matchingJsonPath("$.response_format.type", containing("json_schema")),
                )
                .withRequestBody(
                    containing(
                        "Passage 1 (Printed paper 21/2673, Begründung › B. Besonderer Teil › " +
                            "Zu Artikel 1):\\n[1] Wer die",
                    ),
                )
                .withRequestBody(containing("PART_TIME")),
        )
        assertTrue(meters.find("gen_ai.client.operation").timers().any { it.count() > 0 })
        assertEquals(
            812.0,
            meters
                .find("gen_ai.client.token.usage")
                .tag("gen_ai.token.type", "input")
                .tag("gen_ai.operation.name", "chat")
                .counter()
                ?.count(),
        )
    }

    @Test
    fun `answers nothing found without asking the LLM when search finds nothing`() {
        keyDocuments.hits = emptyList()

        mockMvc.post("/api/assessments") {
            contentType = MediaType.APPLICATION_JSON
            content = REQUEST
        }.andExpect {
            status { isOk() }
            jsonPath("$.verdict") { doesNotExist() }
            jsonPath("$.citations.length()") { value(0) }
        }

        wireMock.verify(0, postRequestedFor(urlPathEqualTo(CHAT_PATH)))
    }

    @TestConfiguration(proxyBeanMethods = false)
    class Config {
        @Bean
        @Primary
        fun stubKeyDocuments() = StubKeyDocuments()
    }
}

/** Returns the hits a test sets, whatever the question. */
class StubKeyDocuments : KeyDocumentApi {
    var hits = emptyList<SearchHit>()

    override fun search(question: String, limit: Int) = hits

    override fun keyDocumentsWithoutText(source: Source) = emptyList<String>()

    override fun saveText(source: Source, sourceId: String, text: String) = Unit
}

private const val CHAT_PATH = "/v1/chat/completions"

private val PROCEDURE_ID = UUID.fromString("01937a00-0000-7000-8000-000000000001")

private val PASSAGE = SearchHit(
    headingPath = "Begründung › B. Besonderer Teil › Zu Artikel 1",
    text = "Wer die gesetzliche Regelaltersgrenze erreicht und weiterarbeitet, kann seinen " +
        "Arbeitslohn bis zu 2 000 Euro im Monat steuerfrei erhalten (sog. Aktivrente).",
    documentNumber = "21/2673",
    pdfUrl = null,
    procedureIds = listOf(PROCEDURE_ID),
    distance = 0.2,
)

private val REQUEST =
    """
    {
      "question": "Ich bin in Rente und arbeite in Teilzeit weiter. Ändert sich etwas bei meinen Steuern?",
      "profile": {
        "base": { "retired": true },
        "work": { "employment": ["EMPLOYEE"], "workingTime": "PART_TIME" }
      }
    }
    """

// The passage has one sentence, so the second citation is dropped.
private val MISTRAL_RESPONSE =
    """
    {
      "id": "1",
      "object": "chat.completion",
      "created": 1765900000,
      "model": "mistral-medium-2604",
      "choices": [{
        "index": 0,
        "finish_reason": "stop",
        "message": {
          "role": "assistant",
          "content": "{\"reasoning\": \"Ja, bis 2 000 Euro im Monat sind steuerfrei.\", \"citations\": [{\"passage\": 1, \"sentences\": [1]}, {\"passage\": 1, \"sentences\": [7]}], \"nothingFound\": false, \"verdict\": \"RELEVANT\"}"
        }
      }],
      "usage": { "prompt_tokens": 812, "completion_tokens": 95, "total_tokens": 907 }
    }
    """
