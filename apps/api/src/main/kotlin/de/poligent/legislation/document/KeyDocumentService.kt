package de.poligent.legislation.document

import de.poligent.legislation.KeyDocumentApi
import de.poligent.legislation.SearchHit
import de.poligent.legislation.Source
import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate

// Ollama in Docker on a Mac takes about 2 seconds per chunk. Small batches stay well under the 30 s
// read timeout.
private const val EMBEDDING_BATCH_SIZE = 5

@Service
class KeyDocumentService(
    private val repository: KeyDocumentRepository,
    private val embeddingModel: EmbeddingModel,
    private val embeddingProperties: EmbeddingProperties,
    private val transaction: TransactionTemplate,
) : KeyDocumentApi {
    override fun keyDocumentsWithoutText(source: Source): List<String> =
        repository.keyDocumentsWithoutText(source)

    override fun saveText(source: Source, sourceId: String, text: String) {
        // Embedding is slow and calls another service, so it runs before the transaction, not
        // inside it.
        val chunks = chunkText(text).chunked(EMBEDDING_BATCH_SIZE).flatMap { batch ->
            batch.zip(embed(batch.map { it.embeddedText }), ::EmbeddedChunk)
        }

        transaction.executeWithoutResult {
            val printedPaperId =
                repository.saveText(source, sourceId, text)
                    ?: error("Unknown Printed paper $sourceId")
            repository.replaceChunks(printedPaperId, chunks)
        }
    }

    override fun search(question: String, limit: Int): List<SearchHit> =
        search(question, limit, Ranking.COMBINED)

    /** Search with one [ranking]. The retrieval eval compares them. */
    fun search(question: String, limit: Int, ranking: Ranking): List<SearchHit> {
        val embedded = embed(listOf(embeddingProperties.queryPrefix + question)).single()
        return repository.search(embedded, keywordQuery(question), ranking, limit)
    }

    private fun embed(texts: List<String>): List<Embedding> {
        val response = embeddingModel.embedForResponse(texts)
        check(response.results.size == texts.size) {
            "Got ${response.results.size} embeddings for ${texts.size} texts"
        }

        return response.results.map { Embedding(it.output, response.metadata.model) }
    }
}
