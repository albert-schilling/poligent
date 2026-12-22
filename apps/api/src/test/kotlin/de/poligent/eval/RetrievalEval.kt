package de.poligent.eval

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import de.poligent.TestcontainersConfiguration
import de.poligent.ingestion.dip.DipBackfillService
import de.poligent.legislation.SearchHit
import de.poligent.legislation.document.KeyDocumentService
import de.poligent.legislation.document.Ranking
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.ai.document.Document
import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.ai.embedding.EmbeddingRequest
import org.springframework.ai.embedding.EmbeddingResponse
import org.springframework.ai.ollama.OllamaEmbeddingModel
import org.springframework.ai.ollama.api.OllamaEmbeddingOptions
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import tools.jackson.dataformat.yaml.YAMLMapper
import tools.jackson.module.kotlin.KotlinModule
import tools.jackson.module.kotlin.readValue
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.time.Duration
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.measureTimedValue

/**
 * Scores how well search finds each eval case's passage, with one embedding model.
 * Loads term 21 from DIP into a fresh database, so it measures our own chunking and search.
 * Run it with `./gradlew :api:evalRetrieval -Pmodel=<model>`, see eval/README.md.
 * As an eval, it may use `ingestion`'s backfill and `legislation`'s service and tables directly.
 */
@Tag("eval")
@SpringBootTest
@Import(TestcontainersConfiguration::class)
class RetrievalEval(
    private val backfill: DipBackfillService,
    private val keyDocuments: KeyDocumentService,
    private val embeddingModel: TimedEmbeddingModel,
    private val jdbc: JdbcClient,
) {
    @Test
    fun `finds the passages of the eval cases`() {
        backfill.backfill(ELECTORAL_TERM)
        val corpusTime = embeddingModel.elapsed
        val models = jdbc
            .sql("select distinct embedding_model from chunks")
            .query { rs, _ -> rs.getString("embedding_model") }
            .list()
        check(models == listOf(candidate.model)) { "Chunks were embedded with $models" }

        val chunks = jdbc
            .sql("select text from chunks")
            .query { rs, _ -> normalize(rs.getString("text")) }
            .list()

        val results = buildList {
            for (case in cases()) {
                // Only cases with a passage can be scored here.
                val passage = normalize(case.passage?.text ?: continue)
                val procedure = requireNotNull(case.procedure) { "${case.id} has no procedure" }
                val procedureId = procedureId(procedure.sourceId)
                val inOneChunk = chunks.any { passage in it }
                for (ranking in Ranking.entries) {
                    val (hits, time) = measureTimedValue {
                        keyDocuments.search(case.question, TOP_K, ranking)
                    }
                    add(
                        CaseResult(
                            id = case.id,
                            ranking = ranking,
                            inOneChunk = inOneChunk,
                            passageRank = hits.rank { passage in normalize(it.text) },
                            procedureRank = hits.rank { procedureId in it.procedureIds },
                            searchTime = time,
                        ),
                    )
                }
            }
        }

        val report = report(results, chunks.size, corpusTime)
        println(report)
        File(property("eval.reports")).apply { mkdirs() }
            .resolve("retrieval-${candidate.model.replace(':', '-')}.md")
            .writeText(report)
    }

    private fun procedureId(sourceId: String): UUID = jdbc
        .sql("select id from procedures where source = 'DIP' and source_id = :sourceId")
        .param("sourceId", sourceId)
        .query(UUID::class.java)
        .single()

    private fun report(results: List<CaseResult>, chunkCount: Int, corpusTime: Duration): String {
        val byRanking = results.groupBy { it.ranking }
        val cases = results.filter { it.ranking == Ranking.COMBINED }
        val splitCount = cases.count { !it.inOneChunk }

        return buildString {
            appendLine("# Retrieval eval: ${candidate.model}")
            appendLine()
            appendLine("- Corpus: $chunkCount chunks, embedded in ${corpusTime.inWholeSeconds} s")
            // A passage split across two chunks can't be found as a whole, so it is a miss.
            appendLine("- Cases: ${cases.size}, $splitCount with the passage split across chunks")
            appendLine()
            appendLine(
                "| Ranking | recall@$SHORT_K | recall@$TOP_K | MRR | Procedure in top $SHORT_K " +
                    "| Median search |",
            )
            appendLine("| --- | --- | --- | --- | --- | --- |")
            for ((ranking, rankingResults) in byRanking) {
                appendLine("| ${ranking.name.lowercase()} | ${scores(rankingResults)} |")
            }
            appendLine()
            val rankings = Ranking.entries.joinToString(", ") { it.name.lowercase() }
            appendLine("| Case | Passage rank: $rankings | Procedure rank |")
            appendLine("| --- | --- | --- |")
            for ((id, caseResults) in results.groupBy { it.id }) {
                val passageRanks = caseResults.joinToString(", ") {
                    if (it.inOneChunk) rankText(it.passageRank) else "split"
                }
                val combined = caseResults.single { it.ranking == Ranking.COMBINED }
                appendLine("| $id | $passageRanks | ${rankText(combined.procedureRank)} |")
            }
        }
    }

    private fun scores(results: List<CaseResult>): String {
        fun recallAt(k: Int) = share(results) { it.passageRank.isAtMost(k) }
        val mrr = results.sumOf { it.passageRank?.let { rank -> 1.0 / rank } ?: 0.0 } / results.size
        val procedureInTop = share(results) { it.procedureRank.isAtMost(SHORT_K) }
        val searchMillis = results.map { it.searchTime.inWholeMilliseconds }.sorted()

        return listOf(
            twoPlaces(recallAt(SHORT_K)),
            twoPlaces(recallAt(TOP_K)),
            twoPlaces(mrr),
            twoPlaces(procedureInTop),
            "${searchMillis[searchMillis.size / 2]} ms",
        ).joinToString(" | ")
    }

    @TestConfiguration(proxyBeanMethods = false)
    class Config {
        @Bean
        @Primary
        fun timedEmbeddingModel(ollama: OllamaEmbeddingModel) =
            TimedEmbeddingModel(ollama, candidate)
    }

    companion object {
        private const val ELECTORAL_TERM = 21

        /** Hits per question. */
        private const val TOP_K = 10

        /** The shorter cut for recall and for the Procedure score. */
        private const val SHORT_K = 5

        private val candidate = property("eval.model").let { model ->
            candidates.find { it.model == model }
                ?: error("Pick a model with -Pmodel: ${candidates.joinToString { it.model }}")
        }

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("spring.ai.ollama.embedding.model") { candidate.model }
            registry.add("legislation.embedding.query-prefix") { candidate.queryPrefix }
            registry.add("spring.ai.ollama.init.pull-model-strategy") { "when_missing" }
        }

        private fun cases(): List<EvalCase> = YAMLMapper
            .builder()
            .addModule(KotlinModule.Builder().build())
            .build()
            .readValue(File(property("eval.cases")))
    }
}

/** A model to compare, with what it needs to be used as its makers recommend. */
class Candidate(
    val model: String,
    /** Put before each question, not before chunks. */
    val queryPrefix: String,
    /** Asks for fewer dimensions than the model has, to fit chunks.embedding. */
    val dimensions: Int? = null,
)

private val candidates = listOf(
    Candidate("snowflake-arctic-embed2", queryPrefix = "query: "),
    Candidate("bge-m3", queryPrefix = ""),
    Candidate(
        "qwen3-embedding:4b",
        queryPrefix = "Instruct: Given a question, retrieve passages of bills that answer it\n" +
            "Query:",
        dimensions = 1024,
    ),
)

/**
 * Makes PDF text and the case's copied text comparable: drops soft hyphens and hyphens before
 * whitespace, and collapses whitespace. This also joins "Kranken- und", on both sides alike.
 */
private fun normalize(text: String) = text
    .replace("\u00AD", "")
    .replace(Regex("""-[\s\p{Z}]+"""), "")
    .replace(Regex("""[\s\p{Z}]+"""), " ")
    .trim()

/** 1-based position of the first matching hit, or null. */
private fun List<SearchHit>.rank(matches: (SearchHit) -> Boolean) =
    indexOfFirst(matches).takeIf { it >= 0 }?.plus(1)

private fun Int?.isAtMost(k: Int) = this != null && this <= k

private fun rankText(rank: Int?) = rank?.toString() ?: "–"

private fun share(results: List<CaseResult>, passes: (CaseResult) -> Boolean) =
    results.count(passes).toDouble() / results.size

private fun twoPlaces(value: Double) = "%.2f".format(Locale.ROOT, value)

/** Set by the Gradle task. */
private fun property(name: String) = requireNotNull(System.getProperty(name)) {
    "$name is not set: run the eval with ./gradlew :api:evalRetrieval"
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class EvalCase(
    val id: String,
    val question: String,
    val procedure: ProcedureRef? = null,
    val passage: Passage? = null,
)

@JsonIgnoreProperties(ignoreUnknown = true)
private data class ProcedureRef(@JsonProperty("source_id") val sourceId: String)

@JsonIgnoreProperties(ignoreUnknown = true)
private data class Passage(val text: String)

private data class CaseResult(
    val id: String,
    val ranking: Ranking,
    val inOneChunk: Boolean,
    val passageRank: Int?,
    val procedureRank: Int?,
    val searchTime: Duration,
)

/** Measures the time spent embedding, and asks for the candidate's dimensions if set. */
class TimedEmbeddingModel(private val ollama: EmbeddingModel, private val candidate: Candidate) :
    EmbeddingModel {
    var elapsed = ZERO
        private set

    // Options replace the configured ones, so they name the model again.
    private val options = candidate.dimensions?.let {
        OllamaEmbeddingOptions.builder().model(candidate.model).dimensions(it).build()
    }

    override fun call(request: EmbeddingRequest): EmbeddingResponse {
        val (response, time) = measureTimedValue {
            ollama.call(EmbeddingRequest(request.instructions, options ?: request.options))
        }
        elapsed += time
        return response
    }

    override fun embed(document: Document): FloatArray =
        call(EmbeddingRequest(listOf(document.text.orEmpty()), null)).result.output
}
