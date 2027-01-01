import kotlin.test.Test
import kotlin.test.assertEquals

class AllowedLicensesTest {
    private val allowed =
        parseAllowedLicenses(
            """
            {
              "licenses": { "MIT": "Permissive.", "Apache-2.0": "Permissive." },
              "urls": {
                "https://example.org/mit": "MIT",
                "https://example.org/gpl": "GPL-3.0-only"
              },
              "exceptions": {
                "org.example:library:1.0.0": "Its POM names no license.",
                "left-pad@1.0.0": "An npm package.",
                "@scope/left-pad@1.0.0": "A scoped npm package."
              }
            }
            """,
        )

    @Test
    fun `allows the listed licenses`() {
        assertEquals(setOf("MIT", "Apache-2.0"), allowed.ids)
    }

    @Test
    fun `allows a URL only if its license is allowed`() {
        assertEquals(mapOf("https://example.org/mit" to "MIT"), allowed.urls)
    }

    @Test
    fun `takes exceptions for Gradle artifacts and ignores those for npm packages`() {
        val expected =
            LicenseException("org.example", "library", "1.0.0", "Its POM names no license.")
        assertEquals(listOf(expected), allowed.exceptions)
    }
}
