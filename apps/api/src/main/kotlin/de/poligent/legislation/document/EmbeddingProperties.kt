package de.poligent.legislation.document

import org.springframework.boot.context.properties.ConfigurationProperties

/** What the embedding model needs besides its name. */
@ConfigurationProperties("legislation.embedding")
data class EmbeddingProperties(
    /** Put before a question, not before a chunk, as the model expects. */
    val queryPrefix: String,
)
