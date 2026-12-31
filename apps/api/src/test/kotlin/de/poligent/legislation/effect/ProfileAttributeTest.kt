package de.poligent.legislation.effect

import org.junit.jupiter.api.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProfileAttributeTest {
    @Test
    fun `flattens the Profile into attributes`() {
        assertEquals(
            listOf(
                "BASE birth_year NUMBER",
                "BASE retired BOOLEAN",
                "WORK employment ENUM_SET",
                "WORK job_seeking BOOLEAN",
                "WORK working_time ENUM needs employment",
                "WORK fixed_term BOOLEAN needs employment",
                "WORK shift_work BOOLEAN needs employment",
                "WORK company_size NUMBER needs employment",
                "EDUCATION education ENUM",
                "FAMILY parent BOOLEAN",
                "FAMILY caring_for_relatives BOOLEAN",
            ),
            profileAttributes.map {
                val needs = it.dependsOn?.let { name -> " needs $name" }.orEmpty()
                "${it.category} ${it.name} ${it.type}$needs"
            },
        )
        assertEquals(
            listOf("FULL_TIME", "PART_TIME", "MINI_JOB"),
            profileAttributes.single { it.name == "working_time" }.values,
        )
    }

    @Test
    fun `tells the LLM which attributes need a condition on another one`() {
        val needing = systemPrompt.lines()
            .filter { it.endsWith("; needs a condition on employment") }
            .map { it.removePrefix("- ").substringBefore(":") }

        assertEquals(listOf("working_time", "fixed_term", "shift_work", "company_size"), needing)
    }

    @Test
    fun `accepts a table that lists the same attributes`() {
        checkAttributes(profileAttributes, stored.reversed())
    }

    @Test
    fun `refuses a table that differs in an attribute`() {
        val differing = listOf(
            stored.drop(1),
            stored + stored[0].copy(name = "sector"),
            listOf(stored[0].copy(type = AttributeType.BOOLEAN)) + stored.drop(1),
            listOf(stored[0].copy(category = AttributeCategory.FAMILY)) + stored.drop(1),
            listOf(stored[0].copy(dependsOn = "employment")) + stored.drop(1),
        )

        for (table in differing) {
            assertFailsWith<IllegalStateException> { checkAttributes(profileAttributes, table) }
        }
    }

    @Test
    fun `refuses two attributes with the same name`() {
        val repeated = profileAttributes + profileAttributes[0].copy(type = AttributeType.BOOLEAN)

        val error = assertFailsWith<IllegalStateException> { checkAttributes(repeated, stored) }

        assertContains(error.message!!, "birth_year")
    }

    private val stored = profileAttributes.map { it.copy(values = emptyList()) }
}
