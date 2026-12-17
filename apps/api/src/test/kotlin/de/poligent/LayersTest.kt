package de.poligent

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import org.junit.jupiter.api.Test
import org.springframework.stereotype.Repository
import org.springframework.stereotype.Service
import org.springframework.web.bind.annotation.RestController

/** Checks the layer names and call directions from docs/conventions/modular-monolith.md. */
class LayersTest {
    @Test
    fun `a class's name and annotation name the same layer`() {
        for ((annotation, suffix) in layers) {
            check(
                annotation,
                classes().that().areAnnotatedWith(annotation).should().haveSimpleNameEndingWith(
                    suffix,
                ),
            )
            check(
                annotation,
                classes().that().haveSimpleNameEndingWith(suffix).should().beAnnotatedWith(
                    annotation,
                ),
            )
        }
    }

    @Test
    fun `calls go down only`() {
        mustNotCall(Repository::class.java, Service::class.java)
        mustNotCall(Service::class.java, RestController::class.java)
        mustNotCall(RestController::class.java, Repository::class.java)
    }

    private fun mustNotCall(caller: Class<out Annotation>, callee: Class<out Annotation>) = check(
        caller,
        noClasses().that().areAnnotatedWith(caller).should().dependOnClassesThat().areAnnotatedWith(
            callee,
        ),
    )

    // No controllers exist yet, so only rules about controllers may match no class.
    private fun check(layer: Class<out Annotation>, rule: ArchRule) =
        rule.allowEmptyShould(layer == RestController::class.java).check(appClasses)
}

private val layers =
    listOf(
        RestController::class.java to "Controller",
        Service::class.java to "Service",
        Repository::class.java to "Repository",
    )

// Imported once for all tests: it reads every class of the app.
private val appClasses =
    ClassFileImporter().withImportOption(ImportOption.DoNotIncludeTests()).importPackages(
        "de.poligent",
    )
