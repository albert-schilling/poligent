package de.poligent.ingestion.dip

import de.poligent.ingestion.http.Throttle
import de.poligent.ingestion.http.withRetries
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.body

/**
 * Reads Procedures and Procedure steps from the DIP API.
 * Sends one request at a time, at most one per request interval, and retries on 429 and 5xx.
 */
@Component
class DipClient(builder: RestClient.Builder, properties: DipProperties) {
    private val restClient =
        builder
            .baseUrl(properties.baseUrl.toString())
            .defaultHeader(HttpHeaders.AUTHORIZATION, "ApiKey ${properties.apiKey}")
            .defaultHeader(HttpHeaders.USER_AGENT, "Poligent")
            .build()

    private val throttle = Throttle(properties.requestInterval)

    // Paths, filters and values are DIP's German names.

    /** All legislative Procedures of an Electoral term. */
    fun procedures(electoralTerm: Int): List<DipProcedure> =
        fetchAll("/vorgang", mapOf("f.wahlperiode" to electoralTerm, "f.vorgangstyp" to "Gesetzgebung"))

    /** All steps of one Procedure. */
    fun steps(procedureId: String): List<DipStep> = fetchAll("/vorgangsposition", mapOf("f.vorgang" to procedureId))

    /** Follows DIP's cursor until it stops changing or every document is loaded. */
    private inline fun <reified T : Any> fetchAll(path: String, filters: Map<String, Any>): List<T> {
        val documents = mutableListOf<T>()
        var cursor: String? = null

        while (true) {
            val page = withRetries { throttle.call { fetchPage<T>(path, filters, cursor) } }
            documents += page.documents
            if (page.cursor == cursor || documents.size >= page.numFound) return documents
            cursor = page.cursor
        }
    }

    private inline fun <reified T : Any> fetchPage(
        path: String,
        filters: Map<String, Any>,
        cursor: String?,
    ): DipPage<T> = restClient
        .get()
        .uri { uri ->
            uri.path(path)
            filters.forEach { (name, value) -> uri.queryParam(name, value) }
            if (cursor != null) uri.queryParam("cursor", cursor)
            uri.build()
        }.retrieve()
        .body<DipPage<T>>() ?: error("DIP sent an empty page for $path")
}
