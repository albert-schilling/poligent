package de.poligent

import org.junit.jupiter.api.Test
import org.springframework.modulith.core.ApplicationModules
import org.springframework.modulith.docs.Documenter
import kotlin.test.assertEquals

class ModularityTest {
    @Test
    fun `modules respect their boundaries`() {
        modules.verify()
    }

    @Test
    fun `has the three modules`() {
        assertEquals(
            setOf("assessment", "ingestion", "legislation"),
            modules.map { it.identifier.toString() }.toSet(),
        )
    }

    @Test
    fun `writes the module diagrams`() {
        // Gradle runs tests in apps/api. The folder is emptied first, so it holds only these files.
        Documenter(modules, Documenter.Options.defaults().withOutputFolder("../../docs/modules"))
            .writeModulesAsPlantUml()
            .writeIndividualModulesAsPlantUml()
    }

    companion object {
        // Built once for all tests: it scans every class of the app.
        private val modules = ApplicationModules.of(PoligentApplication::class.java)
    }
}
