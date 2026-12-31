package de.poligent.ingestion.dip

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import de.poligent.FakeEmbeddingConfiguration
import de.poligent.Http1Only
import de.poligent.TestcontainersConfiguration
import de.poligent.legislation.effect.CHAT_PATH
import de.poligent.legislation.effect.EMPLOYEE_EFFECT
import de.poligent.legislation.effect.mistralAnswer
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.boot.DefaultApplicationArguments
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.transaction.annotation.Transactional
import org.wiremock.spring.ConfigureWireMock
import org.wiremock.spring.EnableWireMock
import org.wiremock.spring.InjectWireMock
import kotlin.test.assertEquals

// Recorded DIP responses of term 21: two labor-law Procedures and one the Scope rule rejects.
// The texts of their three Key documents are cut to their first 4000 characters.
@SpringBootTest(properties = ["dip.request-interval=0s"])
@EnableWireMock(
    ConfigureWireMock(
        baseUrlProperties = ["dip.base-url", "legislation.effect-extraction.base-url"],
        configurationCustomizers = [Http1Only::class],
    ),
)
@Import(TestcontainersConfiguration::class, FakeEmbeddingConfiguration::class)
@Transactional
class DipBackfillServiceTest(
    private val backfill: DipBackfillService,
    private val runner: DipBackfillRunner,
    private val jdbc: JdbcClient,
) {
    @InjectWireMock
    private lateinit var wireMock: WireMockServer

    @BeforeEach
    fun stubDip() {
        wireMock.stubFor(
            get(urlPathEqualTo("/vorgang")).willReturn(okJson(fixture("procedures.json"))),
        )
        for (id in listOf("324929", "334698")) {
            wireMock.stubFor(
                get(urlPathEqualTo("/vorgangsposition"))
                    .withQueryParam("f.vorgang", equalTo(id))
                    .willReturn(okJson(fixture("steps-$id.json"))),
            )
        }
        for (id in listOf("281931", "285353", "288177")) {
            wireMock.stubFor(
                get(urlPathEqualTo("/drucksache-text/$id")).willReturn(
                    okJson(fixture("printed-paper-text-$id.json")),
                ),
            )
        }
    }

    @Test
    fun `saves the labor-law Procedures with their steps and Printed papers`() {
        assertEquals(BackfillResult(procedures = 2, keyDocumentTexts = 3), backfill.backfill(21))

        assertEquals(
            listOf(
                "324929 RULE ENACTED true {Bundesregierung} 2026-04-30 BGBl I 2026, 119",
                "334698 RULE IN_DELIBERATION false {Bundesregierung}  ",
            ),
            jdbc
                .sql(
                    """
                    select concat_ws(
                        ' ', source_id, included_by, legislative_state, requires_consent::text,
                        initiators, coalesce(promulgated_on::text, ''),
                        coalesce(promulgation_citation, '')
                    )
                    from procedures order by source_id
                    """,
                ).query(String::class.java)
                .list(),
        )
        assertEquals(2L, count("entries_into_force"))
        assertEquals(20L, count("procedure_steps"))

        // Plenary protocols aren't stored. Only Parliament's Bills and Committee recommendation are
        // Key documents.
        assertEquals(13L, count("printed_papers"))
        assertEquals(
            listOf("BILL 21/1941", "BILL 21/6178", "COMMITTEE_RECOMMENDATION 21/4325"),
            jdbc
                .sql(
                    """
                    select document_type || ' ' || document_number from printed_papers
                    where is_key_document order by 1
                    """,
                )
                .query(String::class.java)
                .list(),
        )
    }

    @Test
    fun `saves the text of the Key documents and their chunks`() {
        backfill.backfill(21)

        assertEquals(
            listOf("21/1941", "21/4325", "21/6178"),
            jdbc
                .sql(
                    """
                    select document_number from printed_papers
                    where full_text is not null
                        and exists (select from chunks where printed_paper_id = printed_papers.id)
                    order by 1
                    """,
                ).query(String::class.java)
                .list(),
        )
    }

    @Test
    fun `running it again changes nothing`() {
        backfill.backfill(21)
        backfill.backfill(21)

        assertEquals(2L, count("procedures"))
        assertEquals(20L, count("procedure_steps"))
        assertEquals(13L, count("printed_papers"))
        // A text that is already saved isn't fetched again.
        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/drucksache-text/281931")))
    }

    @Test
    fun `starting with --backfill also extracts the Effects, once`() {
        wireMock.stubFor(
            post(urlPathEqualTo(CHAT_PATH)).willReturn(mistralAnswer(EMPLOYEE_EFFECT)),
        )

        runner.run(DefaultApplicationArguments("--backfill=21"))
        runner.run(DefaultApplicationArguments("--backfill=21"))

        // The fixtures are short, so each of the three Key documents is one part.
        assertEquals(3L, count("procedure_effects"))
        wireMock.verify(3, postRequestedFor(urlPathEqualTo(CHAT_PATH)))
    }

    private fun count(table: String) =
        jdbc.sql("select count(*) from $table").query(Long::class.java).single()

    private fun fixture(name: String) = javaClass.getResource("/dip/labor-law/$name")!!.readText()
}
