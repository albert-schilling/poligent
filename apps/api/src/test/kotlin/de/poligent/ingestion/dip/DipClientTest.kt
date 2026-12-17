package de.poligent.ingestion.dip

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.absent
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.status
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.stubbing.Scenario
import de.poligent.TestcontainersConfiguration
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.web.client.HttpClientErrorException
import org.wiremock.spring.ConfigureWireMock
import org.wiremock.spring.EnableWireMock
import org.wiremock.spring.InjectWireMock
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The whole app, not @RestClientTest: that slice skips Spring Boot's HTTP client and Jackson setup,
// so it would test another HTTP client than production.
@SpringBootTest(properties = ["dip.api-key=test-key", "dip.request-interval=0s"])
@EnableWireMock(ConfigureWireMock(baseUrlProperties = ["dip.base-url"]))
@Import(TestcontainersConfiguration::class)
class DipClientTest(private val dip: DipClient) {
    @InjectWireMock
    private lateinit var wireMock: WireMockServer

    @Test
    fun `reads every page by following the cursor`() {
        stubProcedurePages()

        val procedures = dip.procedures(21)

        assertEquals(listOf("342903", "342195", "325332"), procedures.map { it.id })
    }

    @Test
    fun `maps DIP's fields`() {
        stubProcedurePages()

        val enacted = dip.procedures(21).single { it.id == "325332" }

        assertEquals("Verkündet", enacted.dipStatus)
        assertEquals(listOf("Landwirtschaft und Ernährung"), enacted.subjectAreas)
        assertEquals(
            DipDescriptor("Antibiotikum", "Sachbegriffe", isCentral = false),
            enacted.descriptors.first(),
        )
        assertEquals(LocalDate.of(2026, 3, 9), enacted.promulgations.first().promulgatedOn)
    }

    @Test
    fun `sends the API key, the user agent and the filters`() {
        stubProcedurePages()

        dip.procedures(21)

        wireMock.verify(
            getRequestedFor(urlPathEqualTo("/vorgang"))
                .withHeader("Authorization", equalTo("ApiKey test-key"))
                .withHeader("User-Agent", equalTo("Poligent"))
                .withQueryParam("f.wahlperiode", equalTo("21"))
                .withQueryParam("f.vorgangstyp", equalTo("Gesetzgebung"))
                .withQueryParam("cursor", equalTo("cursor-1")),
        )
    }

    @Test
    fun `reads the steps of a Procedure`() {
        wireMock.stubFor(
            get(urlPathEqualTo("/vorgangsposition")).willReturn(okJson(fixture("steps.json"))),
        )

        val steps = dip.steps("325332")

        assertEquals(listOf("Gesetzentwurf", "Empfehlungen der Ausschüsse"), steps.map { it.title })
        assertEquals("426/25", steps.first().document.documentNumber)
        wireMock.verify(
            getRequestedFor(urlPathEqualTo("/vorgangsposition")).withQueryParam(
                "f.vorgang",
                equalTo("325332"),
            ),
        )
    }

    @Test
    fun `a Printed paper without text has none`() {
        wireMock.stubFor(
            get(urlPathEqualTo("/drucksache-text/1")).willReturn(
                status(404).withBody("""{"code":404,"message":"ID not found: 1"}"""),
            ),
        )

        assertNull(dip.printedPaperText("1"))
    }

    @Test
    fun `retries after too many requests`() {
        val path = urlPathEqualTo("/vorgangsposition")
        wireMock.stubFor(
            get(path)
                .inScenario("rate limit")
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(status(429).withHeader("Retry-After", "0"))
                .willSetStateTo("open"),
        )
        wireMock.stubFor(
            get(path).inScenario("rate limit").whenScenarioStateIs("open").willReturn(
                okJson(fixture("steps.json")),
            ),
        )

        val steps = dip.steps("325332")

        assertEquals(2, steps.size)
        wireMock.verify(2, getRequestedFor(path))
    }

    @Test
    fun `does not retry a rejected API key`() {
        wireMock.stubFor(get(urlPathEqualTo("/vorgang")).willReturn(status(401)))

        assertThrows<HttpClientErrorException.Unauthorized> { dip.procedures(21) }

        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/vorgang")))
    }

    private fun stubProcedurePages() {
        val path = urlPathEqualTo("/vorgang")
        wireMock.stubFor(
            get(path).withQueryParam("cursor", absent()).willReturn(
                okJson(fixture("procedures-page-1.json")),
            ),
        )
        wireMock.stubFor(
            get(path).withQueryParam("cursor", equalTo("cursor-1")).willReturn(
                okJson(fixture("procedures-page-2.json")),
            ),
        )
    }

    private fun fixture(name: String) = javaClass.getResource("/dip/$name")!!.readText()
}
