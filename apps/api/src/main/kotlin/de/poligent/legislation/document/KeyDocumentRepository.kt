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

    /** Returns the Printed paper's ID, or null if we don't know it. */
    fun saveText(source: Source, sourceId: String, text: String): UUID? = jdbc
        .sql(
            """
            update printed_papers set full_text = :text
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
     * Only compares with chunks of the same model: vectors of different models don't mean the same.
     */
    fun search(embedding: Embedding, limit: Int): List<SearchHit> = jdbc
        .sql(
            """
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
            from chunks c
            join printed_papers p on p.id = c.printed_paper_id
            where c.embedding_model = :embeddingModel
            order by distance
            limit :limit
            """,
        ).params(
            mapOf(
                "embedding" to embedding.vector.toVector(),
                "embeddingModel" to embedding.model,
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
