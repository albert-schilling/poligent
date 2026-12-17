package de.poligent.ingestion.dip

import de.poligent.legislation.IncludedBy
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DipScopeRulesTest {
    @Test
    fun `includes a Procedure by its Subject area`() {
        assertEquals(
            IncludedBy.RULE,
            rules.includedBy(procedure(subjectAreas = listOf("Arbeit und Beschäftigung"))),
        )
    }

    @Test
    fun `includes a Procedure by its Central descriptor, but not by a minor one`() {
        assertEquals(
            IncludedBy.RULE,
            rules.includedBy(procedure(descriptor = DipDescriptor("Mindestlohn", "", true))),
        )
        assertNull(
            rules.includedBy(procedure(descriptor = DipDescriptor("Mindestlohn", "", false))),
        )
    }

    @Test
    fun `the manual lists include and exclude by DIP ID`() {
        assertEquals(IncludedBy.MANUAL, rules.includedBy(procedure(id = "included")))
        assertNull(
            rules.includedBy(
                procedure(id = "excluded", subjectAreas = listOf("Arbeit und Beschäftigung")),
            ),
        )
    }
}

private val rules =
    DipScopeRules(
        subjectAreas = listOf("Arbeit und Beschäftigung"),
        centralDescriptors = listOf("Mindestlohn"),
        include = listOf("included"),
        exclude = listOf("excluded"),
    )

private fun procedure(
    id: String = "1",
    subjectAreas: List<String> = emptyList(),
    descriptor: DipDescriptor? = null,
) = DipProcedure(
    id = id,
    electoralTerm = 21,
    title = "A bill",
    subjectAreas = subjectAreas,
    descriptors = listOfNotNull(descriptor),
    updatedAt = OffsetDateTime.parse("2026-12-01T00:00:00Z"),
)
