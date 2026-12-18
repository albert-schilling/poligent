package de.poligent.eval

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import de.poligent.TestcontainersConfiguration
import de.poligent.assessment.relevance.Profile
import de.poligent.assessment.relevance.RelevanceAssessment
import de.poligent.assessment.relevance.RelevanceAssessmentService
import de.poligent.assessment.relevance.Verdict.NOT_RELEVANT
import de.poligent.assessment.relevance.Verdict.RELEVANT
import de.poligent.ingestion.dip.DipBackfillService
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import tools.jackson.databind.PropertyNamingStrategies
import tools.jackson.dataformat.yaml.YAMLMapper
import tools.jackson.module.kotlin.KotlinModule
import tools.jackson.module.kotlin.readValue
import java.io.File
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.measureTimedValue

/**
 * Scores the Relevance assessment of each eval case, with one chat model.
 * Loads term 21 from DIP into a fresh database and asks the chat model for real.
 * Run it with `./gradlew :api:evalRelevance -Pmodel=<model>`, see eval/README.md.
 * As an eval, it may use `ingestion`'s backfill.
 */
@Tag("eval")
@SpringBootTest
@Import(TestcontainersConfiguration::class)
class RelevanceEval(
    private val backfill: DipBackfillService,
    private val assessments: RelevanceAssessmentService,
) {
    @Test
    fun `assesses the eval cases`() {
        backfill.backfill(ELECTORAL_TERM)

        // The same question can get another answer, so each run asks every case again.
        val cases = cases()
        val runs = (1..runCount).map {
            cases.map { case ->
                val (assessment, time) = measureTimedValue {
                    runCatching { assessments.assess(case.question, case.profile) }
                }
                RelevanceResult(case, assessment, time)
            }
        }

        val report = report(cases, runs)
        println(report)
        File(property("eval.reports")).apply { mkdirs() }
            .resolve("relevance-$model.md")
            .writeText(report)
    }

    private fun report(cases: List<RelevanceCase>, runs: List<List<RelevanceResult>>): String {
        val results = runs.flatten()
        val failed = results.count { it.assessment.isFailure }
        val withPassage = results.filter { it.case.passage != null }
        val seconds = results.map { it.time.inWholeMilliseconds / 1000.0 }.sorted()
        val accuracyPerRun = runs.joinToString { run -> twoPlaces(share(run) { it.correct }) }

        return buildString {
            appendLine("# Relevance eval: $model")
            appendLine()
            appendLine("- Cases: ${cases.size}, runs: ${runs.size}, failed answers: $failed")
            val accuracy = twoPlaces(share(results) { it.correct })
            appendLine("- Verdict accuracy: $accuracy (runs: $accuracyPerRun)")
            appendLine(
                "- Hard errors: ${results.count { it.hardError }} of ${results.size} answers",
            )
            appendLine(
                "- Cites the case's passage: ${twoPlaces(share(withPassage) { it.citesPassage })}",
            )
            appendLine("- Median time: ${twoPlaces(seconds[seconds.size / 2])} s")
            appendLine("- Slowest: ${twoPlaces(seconds.last())} s")
            appendLine()
            appendLine("| Case | Expected | Answers | Right |")
            appendLine("| ---- | -------- | ------- | ----- |")
            for (case in cases) {
                val answers = results.filter { it.case == case }
                appendLine(
                    "| ${case.id} | ${case.expected} | ${answers.joinToString { it.answer }} " +
                        "| ${answers.count { it.correct }}/${answers.size} |",
                )
            }
        }
    }

    companion object {
        private const val ELECTORAL_TERM = 21

        private val model = property("eval.model").ifEmpty {
            error("Pick a chat model with -Pmodel, such as mistral-medium-2604")
        }

        private val runCount = property("eval.runs").toInt()

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("spring.ai.mistralai.chat.model") { model }
            // Reasoning models can think for longer than the app's read timeout.
            registry.add("spring.http.clients.read-timeout") { "120s" }
        }

        private fun cases(): List<RelevanceCase> = YAMLMapper
            .builder()
            .addModule(KotlinModule.Builder().build())
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build()
            .readValue(File(property("eval.cases")))
    }
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class RelevanceCase(
    val id: String,
    val question: String,
    val profile: Profile = Profile(),
    /** A Verdict, or NOTHING_FOUND. */
    val expected: String,
    val passage: CasePassage? = null,
)

@JsonIgnoreProperties(ignoreUnknown = true)
private data class CasePassage(val text: String)

private class RelevanceResult(
    val case: RelevanceCase,
    val assessment: Result<RelevanceAssessment>,
    val time: Duration,
) {
    val answer = assessment.fold(
        onSuccess = { it.verdict?.name ?: "NOTHING_FOUND" },
        onFailure = { "failed: ${it::class.simpleName}" },
    )

    val correct = answer == case.expected

    /** Relevant where the Bill excludes the person, or the other way round. */
    val hardError = setOf(answer, case.expected) == setOf(RELEVANT.name, NOT_RELEVANT.name)

    /** A citation and the case's passage overlap, one within the other. */
    val citesPassage = case.passage?.let { passage ->
        val expected = normalize(passage.text)
        assessment.getOrNull()?.citations.orEmpty().any {
            val quote = normalize(it.quote)
            quote in expected || expected in quote
        }
    } ?: false
}

/** Drops soft hyphens and hyphens at line ends, and collapses whitespace. */
private fun normalize(text: String) = text
    .replace("\u00AD", "")
    .replace(Regex("""-[\s\p{Z}]+"""), "")
    .replace(Regex("""[\s\p{Z}]+"""), " ")
    .trim()

private fun share(results: List<RelevanceResult>, passes: (RelevanceResult) -> Boolean) =
    results.count(passes).toDouble() / results.size

private fun twoPlaces(value: Double) = "%.2f".format(Locale.ROOT, value)

/** Set by the Gradle task. */
private fun property(name: String) = requireNotNull(System.getProperty(name)) {
    "$name is not set: run the eval with ./gradlew :api:evalRelevance"
}
