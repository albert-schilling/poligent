package de.poligent.legislation.effect

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.containing
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED
import de.poligent.FakeEmbeddingConfiguration
import de.poligent.Http1Only
import de.poligent.TestcontainersConfiguration
import de.poligent.legislation.DocumentType
import de.poligent.legislation.EffectApi
import de.poligent.legislation.EffectExtractionResult
import de.poligent.legislation.KeyDocumentApi
import de.poligent.legislation.LegislationApi
import de.poligent.legislation.Source
import de.poligent.legislation.bill
import de.poligent.legislation.procedure
import io.micrometer.core.instrument.MeterRegistry
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import org.wiremock.spring.ConfigureWireMock
import org.wiremock.spring.EnableWireMock
import org.wiremock.spring.InjectWireMock
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest(
    properties = [
        "legislation.effect-extraction.retry-delay=1ms",
        // Each sentence of the test documents becomes a part of its own.
        "legislation.effect-extraction.max-part-words=5",
    ],
)
@EnableWireMock(
    ConfigureWireMock(
        baseUrlProperties = ["legislation.effect-extraction.base-url"],
        configurationCustomizers = [Http1Only::class],
    ),
)
@Import(TestcontainersConfiguration::class, FakeEmbeddingConfiguration::class)
@Transactional
class EffectExtractionServiceTest(
    private val legislation: LegislationApi,
    private val keyDocuments: KeyDocumentApi,
    private val effects: EffectApi,
    private val model: EffectModel,
    private val properties: EffectExtractionProperties,
    private val transaction: TransactionTemplate,
    private val jdbc: JdbcClient,
    private val meters: MeterRegistry,
) {
    @InjectWireMock
    private lateinit var wireMock: WireMockServer

    @Test
    fun `stores an Effect with its Affected group, quotes and origin`() {
        saveBill("1", WAGE)
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT))

        assertEquals(EffectExtractionResult(1, 0), effects.extractMissingEffects())

        assertEquals(
            listOf(
                "1|21/1|Arbeitnehmer|Der Mindestlohn steigt.|HIGH|true|$WAGE|" +
                    "mistral-large-4-0|${model.promptVersion}|$attributesVersion",
            ),
            strings(
                """
                select concat_ws(
                    '|', p.source_id, d.document_number, e.addressee_quote, e.effect,
                    e.impact_level, e.is_fully_mapped::text, e.cited_passage, e.model,
                    e.prompt_version, e.attributes_version
                )
                from procedure_effects e
                join procedures p on p.id = e.procedure_id
                join printed_papers d on d.id = e.printed_paper_id
                """,
            ),
        )
        // The age isn't an attribute of its own.
        assertEquals(
            listOf("birth_year true LTE 17", "employment false CONTAINS EMPLOYEE"),
            strings(
                """
                select concat_ws(' ', a.name, c.is_age::text, c.operator, c.value)
                from affected_group_criteria c
                join profile_attributes a on a.id = c.profile_attribute_id
                order by 1
                """,
            ),
        )
    }

    @Test
    fun `asks for numbered sentences in a JSON schema and records the call`() {
        val inputTokens = tokens("input")
        val outputTokens = tokens("output")
        saveBill("1", WAGE)
        answer(WAGE, mistralAnswer())

        effects.extractMissingEffects()

        val attribute = "$.response_format.json_schema.schema.properties.effects.items" +
            ".properties.criteria.items.properties.attribute.enum"
        wireMock.verify(
            1,
            postRequestedFor(urlPathEqualTo(CHAT_PATH))
                .withRequestBody(matchingJsonPath("$.model", equalTo("mistral-large-4-0")))
                .withRequestBody(matchingJsonPath("$.max_tokens", equalTo("32000")))
                .withRequestBody(matchingJsonPath("$.response_format.type", equalTo("json_schema")))
                .withRequestBody(matchingJsonPath("$attribute[?(@ == 'company_size')]"))
                .withRequestBody(matchingJsonPath("$attribute[?(@ == 'age')]"))
                .withRequestBody(containing("[1] $WAGE")),
        )
        assertTrue(
            meters
                .find("gen_ai.client.operation")
                .tag("gen_ai.request.model", "mistral-large-4-0")
                .timers()
                .any { it.count() > 0 },
        )
        assertEquals(4000.0, tokens("input") - inputTokens)
        assertEquals(300.0, tokens("output") - outputTokens)
    }

    @Test
    fun `counts stored Effects by whether they are fully mapped`() {
        val mapped = storedEffects("true")
        val notMapped = storedEffects("false")
        saveBill("1", WAGE)
        val narrower =
            EMPLOYEE_EFFECT.replace(""""fullyMapped": true""", """"fullyMapped": false""")
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT, narrower, narrower))

        effects.extractMissingEffects()

        assertEquals(1.0, storedEffects("true") - mapped)
        assertEquals(2.0, storedEffects("false") - notMapped)
    }

    @Test
    fun `asks once per document, also if it has no Effects`() {
        saveBill("1", WAGE)
        answer(WAGE, mistralAnswer())

        effects.extractMissingEffects()

        assertEquals(EffectExtractionResult(0, 0), effects.extractMissingEffects())
        wireMock.verify(1, postRequestedFor(urlPathEqualTo(CHAT_PATH)))
    }

    @Test
    fun `stores a group once, whichever documents address it`() {
        saveBill("1", WAGE)
        saveBill("2", LEAVE)
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT))
        answer(LEAVE, mistralAnswer(EMPLOYEE_EFFECT))

        effects.extractMissingEffects()

        assertEquals(2, count("procedure_effects"))
        assertEquals(1, count("affected_groups"))
        assertEquals(2, count("affected_group_criteria"))
    }

    @Test
    fun `gives a Procedure that cites the document later its Effects without asking again`() {
        saveBill("1", WAGE)
        legislation.save(procedure("2", bill("bill-1", "21/1")))
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT))
        effects.extractMissingEffects()
        assertEquals(listOf("1 21/1", "2 21/1"), effectOrigins())

        legislation.save(procedure("3", bill("bill-1", "21/1")))

        assertEquals(EffectExtractionResult(0, 0), effects.extractMissingEffects())
        assertEquals(listOf("1 21/1", "2 21/1", "3 21/1"), effectOrigins())
        wireMock.verify(1, postRequestedFor(urlPathEqualTo(CHAT_PATH)))
    }

    @Test
    fun `deletes a Procedure's Effects when its step cites another document`() {
        saveBill("1", WAGE)
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT))
        effects.extractMissingEffects()

        saveBill("1", LEAVE, billId = "2")
        answer(LEAVE, mistralAnswer())
        effects.extractMissingEffects()

        assertEquals(emptyList(), effectOrigins())
        assertEquals(0, count("affected_groups"))

        // Nobody cited the first document for a while, so its Effects are gone.
        legislation.save(procedure("2", bill("bill-1", "21/1")))
        assertEquals(EffectExtractionResult(1, 0), effects.extractMissingEffects())
        assertEquals(listOf("2 21/1"), effectOrigins())
    }

    @Test
    fun `moves the Effects along when the step moves to another Procedure`() {
        saveBill("1", WAGE)
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT))
        effects.extractMissingEffects()

        val other = procedure("2", bill("bill-1", "21/1"))
        legislation.save(other.copy(steps = other.steps.map { it.copy(sourceId = "step-1") }))

        assertEquals(EffectExtractionResult(0, 0), effects.extractMissingEffects())
        assertEquals(listOf("2 21/1"), effectOrigins())
        wireMock.verify(1, postRequestedFor(urlPathEqualTo(CHAT_PATH)))
    }

    @Test
    fun `deletes the Effects of a document that is no longer a Key document`() {
        saveBill("1", WAGE)
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT))
        effects.extractMissingEffects()

        val paper = bill("bill-1", "21/1")
        legislation.save(procedure("1", paper.copy(documentType = DocumentType.OTHER)))
        assertEquals(EffectExtractionResult(0, 0), effects.extractMissingEffects())
        assertEquals(emptyList(), effectOrigins())
        assertEquals(0, count("affected_groups"))

        legislation.save(procedure("1", paper))
        assertEquals(EffectExtractionResult(1, 0), effects.extractMissingEffects())
        assertEquals(listOf("1 21/1"), effectOrigins())
    }

    @Test
    fun `stores nothing if the text changes while the LLM reads it`() {
        saveBill("1", WAGE)
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT))
        answer(LEAVE, mistralAnswer(EMPLOYEE_EFFECT))
        val changing = object : EffectRepository(jdbc) {
            override fun keyDocument(id: UUID) =
                super.keyDocument(id).also { keyDocuments.saveText(Source.DIP, "bill-1", LEAVE) }
        }

        assertEquals(EffectExtractionResult(0, 1), service(changing).extractMissingEffects())
        assertEquals(0, count("procedure_effects"))

        assertEquals(EffectExtractionResult(1, 0), effects.extractMissingEffects())
        assertEquals(listOf(LEAVE), strings("select cited_passage from procedure_effects"))
    }

    @Test
    fun `goes on when a document vanishes`() {
        saveBill("1", WAGE)
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT))
        val vanishing = object : EffectRepository(jdbc) {
            override fun keyDocumentsToExtract() =
                listOf(UUID.randomUUID()) + super.keyDocumentsToExtract()
        }

        assertEquals(EffectExtractionResult(1, 1), service(vanishing).extractMissingEffects())
    }

    @Test
    fun `stores nothing of a document if one part is cut off, and tries it again`() {
        saveBill("1", "$WAGE $LEAVE")
        saveBill("2", PENSION)
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT))
        answer(LEAVE, mistralAnswer(EMPLOYEE_EFFECT, finishReason = "length"))
        answer(PENSION, mistralAnswer())

        assertEquals(EffectExtractionResult(1, 1), effects.extractMissingEffects())
        assertEquals(0, count("procedure_effects"))

        answer(LEAVE, mistralAnswer())
        assertEquals(EffectExtractionResult(1, 0), effects.extractMissingEffects())
        assertEquals(1, count("procedure_effects"))
    }

    @Test
    fun `extracts a changed text again and deletes unused groups`() {
        saveBill("1", WAGE)
        answer(WAGE, mistralAnswer(EMPLOYEE_EFFECT))
        effects.extractMissingEffects()

        keyDocuments.saveText(Source.DIP, "bill-1", WAGE)
        assertEquals(EffectExtractionResult(0, 0), effects.extractMissingEffects())

        keyDocuments.saveText(Source.DIP, "bill-1", LEAVE)
        answer(LEAVE, mistralAnswer())
        assertEquals(EffectExtractionResult(1, 0), effects.extractMissingEffects())
        assertEquals(0, count("procedure_effects"))
        assertEquals(0, count("affected_groups"))
    }

    @Test
    fun `waits and asks again when Mistral says there are too many requests`() {
        saveBill("1", WAGE)
        wireMock.stubFor(
            post(urlPathEqualTo(CHAT_PATH))
                .inScenario("limit")
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withStatus(429))
                .willSetStateTo("free"),
        )
        wireMock.stubFor(
            post(urlPathEqualTo(CHAT_PATH))
                .inScenario("limit")
                .whenScenarioStateIs("free")
                .willReturn(mistralAnswer(EMPLOYEE_EFFECT)),
        )

        assertEquals(EffectExtractionResult(1, 0), effects.extractMissingEffects())
        assertEquals(1, count("procedure_effects"))
    }

    @Test
    fun `gives up after a few retries, and doesn't retry a wrong request`() {
        saveBill("1", WAGE)
        saveBill("2", LEAVE)
        answer(WAGE, aResponse().withStatus(503))
        answer(LEAVE, aResponse().withStatus(400))

        assertEquals(EffectExtractionResult(0, 2), effects.extractMissingEffects())

        wireMock.verify(4, requestsAbout(WAGE))
        wireMock.verify(1, requestsAbout(LEAVE))
    }

    private fun saveBill(id: String, text: String, billId: String = id) {
        legislation.save(procedure(id, bill("bill-$billId", "21/$billId")))
        keyDocuments.saveText(Source.DIP, "bill-$billId", text)
    }

    private fun service(repository: EffectRepository) =
        EffectExtractionService(repository, model, properties, transaction, meters)

    /** The Procedure and the document of each stored Effect. */
    private fun effectOrigins() = strings(
        """
        select p.source_id || ' ' || d.document_number
        from procedure_effects e
        join procedures p on p.id = e.procedure_id
        join printed_papers d on d.id = e.printed_paper_id
        order by 1
        """,
    )

    /** What Mistral answers about the part with this sentence. */
    private fun answer(sentence: String, response: ResponseDefinitionBuilder) {
        wireMock.stubFor(
            post(urlPathEqualTo(CHAT_PATH))
                .withRequestBody(containing(sentence))
                .willReturn(response),
        )
    }

    private fun requestsAbout(sentence: String) =
        postRequestedFor(urlPathEqualTo(CHAT_PATH)).withRequestBody(containing(sentence))

    private fun tokens(type: String) = meters
        .find("gen_ai.client.token.usage")
        .tag("gen_ai.token.type", type)
        .tag("gen_ai.request.model", "mistral-large-4-0")
        .counter()
        ?.count() ?: 0.0

    private fun storedEffects(fullyMapped: String) = meters
        .counter("legislation.effects.stored", "fully_mapped", fullyMapped)
        .count()

    private fun count(table: String): Int =
        jdbc.sql("select count(*) from $table").query { rs, _ -> rs.getInt(1) }.single()

    private fun strings(sql: String): List<String> =
        jdbc.sql(sql).query { rs, _ -> rs.getString(1) }.list()
}

private const val WAGE = "Arbeitnehmer erhalten mehr Mindestlohn."
private const val LEAVE = "Arbeitnehmer erhalten mehr Urlaub."
private const val PENSION = "Rentner erhalten mehr Rente."
