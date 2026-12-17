package de.poligent

import org.springframework.ai.document.Document
import org.springframework.ai.embedding.Embedding
import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.ai.embedding.EmbeddingRequest
import org.springframework.ai.embedding.EmbeddingResponse
import org.springframework.ai.embedding.EmbeddingResponseMetadata
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import kotlin.math.sqrt

/** As in the chunks.embedding column. */
const val EMBEDDING_DIMENSIONS = 1024

/** Replaces Ollama in tests, so they need no model and no network. */
@TestConfiguration(proxyBeanMethods = false)
class FakeEmbeddingConfiguration {
    @Bean
    @Primary
    fun fakeEmbeddingModel() = FakeEmbeddingModel()
}

/**
 * Embeds a text as its counted words, hashed into [EMBEDDING_DIMENSIONS] dimensions.
 * Texts that share words come out close, which is enough to test the ranking.
 */
class FakeEmbeddingModel : EmbeddingModel {
    /** Every text it was asked to embed, in order. */
    val inputs = mutableListOf<String>()

    override fun call(request: EmbeddingRequest): EmbeddingResponse {
        inputs += request.instructions
        return EmbeddingResponse(
            request.instructions.mapIndexed { index, text -> Embedding(vector(text), index) },
            EmbeddingResponseMetadata().apply { model = "fake" },
        )
    }

    override fun embed(document: Document) = vector(document.text.orEmpty())

    private fun vector(text: String): FloatArray {
        val vector = FloatArray(EMBEDDING_DIMENSIONS)
        for (word in text.lowercase().split(Regex("""\W+""")).filter { it.isNotEmpty() }) {
            vector[Math.floorMod(word.hashCode(), vector.size)] += 1f
        }
        val length = sqrt(vector.sumOf { (it * it).toDouble() }).toFloat()
        return if (length == 0f) vector else FloatArray(vector.size) { vector[it] / length }
    }
}
