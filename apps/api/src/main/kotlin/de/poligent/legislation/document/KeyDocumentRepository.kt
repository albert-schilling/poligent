package de.poligent.legislation.document

import de.poligent.legislation.SearchHit
import de.poligent.legislation.Source
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.util.UUID
import kotlin.jvm.optionals.getOrNull

/**
 * Reads and writes Key document text and chunks with plain SQL (ADR 0009).
 * Only SQL here: the rules live in [KeyDocumentService].
 */
@Repository
class KeyDocumentRepository(private val jdbc: JdbcClient) {
    fun keyDocumentsWithoutText(source: Source): List<String> = jdbc
        .sql(
            """
            select source_id from printed_papers
            where source = :source and is_key_document and full_text is null
            order by source_id
            """,
        ).param("source", source.name)
        .query { rs, _ -> rs.getString("source_id") }
        .list()

    /**
     * Returns the Printed paper's ID, or null if we don't know it. The Effects of a changed text
     * have to be extracted again.
     */
    fun saveText(source: Source, sourceId: String, text: String): UUID? = jdbc
        .sql(
            """
            update printed_papers set
                full_text = :text,
                effects_extracted_at =
                    case when full_text = :text then effects_extracted_at end
            where source = :source and source_id = :sourceId
            returning id
            """,
        )
        .params(mapOf("text" to text, "source" to source.name, "sourceId" to sourceId))
        .query(UUID::class.java)
        .optional()
        .getOrNull()

    fun replaceChunks(printedPaperId: UUID, chunks: List<EmbeddedChunk>) {
        jdbc.sql("delete from chunks where printed_paper_id = :printedPaperId")
            .param("printedPaperId", printedPaperId)
            .update()

        chunks.forEachIndexed { position, embedded ->
            jdbc
                .sql(
                    """
                    insert into chunks (
                        printed_paper_id, position, heading_path, text, embedding, embedding_model
                    )
                    values (
                        :printedPaperId, :position, :headingPath, :text,
                        cast(:embedding as vector), :embeddingModel
                    )
                    """,
                ).params(
                    mapOf(
                        "printedPaperId" to printedPaperId,
                        "position" to position,
                        "headingPath" to embedded.chunk.headingPath,
                        "text" to embedded.chunk.text,
                        "embedding" to embedded.embedding.vector.toVector(),
                        "embeddingModel" to embedded.embedding.model,
                    ),
                ).update()
        }
    }

    /**
     * Ranks chunks by meaning and by keywords, and fuses both rankings: each chunk scores
     * 1 / (60 + rank) in each ranking it appears in, times the ranking's weight. Chunks with the
     * same keyword score, which is common, are ranked by meaning. Only compares with chunks of the
     * same model: vectors of different models don't mean the same.
     *
     * @param keywordQuery one query for `websearch_to_tsquery`, built in `Keywords.kt`; may be empty
     */
    fun search(
        embedding: Embedding,
        keywordQuery: String,
        ranking: Ranking,
        limit: Int,
    ): List<SearchHit> {
        // Each ranking contributes at most CANDIDATES chunks, so more could never be ranked fully.
        require(limit <= CANDIDATES) { "limit $limit is over $CANDIDATES" }

        return jdbc
            .sql(
                """
                with semantic as (
                    select
                        id,
                        row_number() over (
                            order by embedding <=> cast(:embedding as vector)
                        ) as rank
                    from chunks
                    where embedding_model = :embeddingModel
                    order by rank
                    limit :candidates
                ),
                keyword as (
                    select
                        id,
                        row_number() over (
                            order by
                                ts_rank_cd(search_vector, query) desc,
                                embedding <=> cast(:embedding as vector)
                        ) as rank
                    from chunks, websearch_to_tsquery('german', :keywordQuery) as query
                    where embedding_model = :embeddingModel and search_vector @@ query
                    order by rank
                    limit :candidates
                ),
                fused as (
                    select
                        coalesce(s.id, k.id) as id,
                        coalesce(:semanticWeight / (:rrfK + s.rank), 0)
                            + coalesce(:keywordWeight / (:rrfK + k.rank), 0) as score
                    from semantic s
                    full outer join keyword k on k.id = s.id
                )
                select
                    c.heading_path,
                    c.text,
                    p.document_number,
                    p.pdf_url,
                    array(
                        select distinct s.procedure_id from procedure_steps s
                        where s.printed_paper_id = p.id
                    ) as procedure_ids,
                    c.embedding <=> cast(:embedding as vector) as distance
                from fused f
                join chunks c on c.id = f.id
                join printed_papers p on p.id = c.printed_paper_id
                where f.score > 0
                order by f.score desc, distance
                limit :limit
                """,
            ).params(
                mapOf(
                    "embedding" to embedding.vector.toVector(),
                    "embeddingModel" to embedding.model,
                    "keywordQuery" to keywordQuery,
                    "semanticWeight" to ranking.semanticWeight,
                    "keywordWeight" to ranking.keywordWeight,
                    "rrfK" to RRF_K,
                    "candidates" to CANDIDATES,
                    "limit" to limit,
                ),
            )
            .query { rs, _ ->
                SearchHit(
                    headingPath = rs.getString("heading_path"),
                    text = rs.getString("text"),
                    documentNumber = rs.getString("document_number"),
                    pdfUrl = rs.getString("pdf_url"),
                    procedureIds = rs.getUuids("procedure_ids"),
                    distance = rs.getDouble("distance"),
                )
            }.list()
    }
}

/** Which rankings a search fuses, and how much each counts. */
enum class Ranking(val semanticWeight: Double, val keywordWeight: Double) {
    SEMANTIC(1.0, 0.0),
    KEYWORD(0.0, 1.0),
    COMBINED(1.0, 1.0),
}

// Reciprocal rank fusion's usual constant: it keeps the top ranks from outweighing all others.
private const val RRF_K = 60

// How many chunks each ranking contributes before they are fused: far more than the 10 a search
// returns. 200 changed nothing in the retrieval eval.
private const val CANDIDATES = 50

/**
 * A vector and the model that made it, as the model reports it.
 * A plain class, not a data class: arrays don't compare by value, so a data class's equals would
 * mislead.
 */
class Embedding(val vector: FloatArray, val model: String)

class EmbeddedChunk(val chunk: Chunk, val embedding: Embedding)

/** A Postgres `uuid[]` column as a list. The JDBC driver returns it as an untyped Java array. */
private fun ResultSet.getUuids(column: String): List<UUID> =
    (getArray(column).array as Array<*>).map { it as UUID }

/** pgvector's text form, such as `[0.1,0.2]`. */
private fun FloatArray.toVector() = joinToString(",", "[", "]")
