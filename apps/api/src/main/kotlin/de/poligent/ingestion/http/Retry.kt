package de.poligent.ingestion.http

import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClientResponseException
import java.time.Duration

private const val MAX_RETRIES = 4

/**
 * Runs the request and retries it up to 4 times on 429, 5xx and network errors such as timeouts.
 * Spring's RetryTemplate can't read Retry-After from the response, so this is a small loop.
 */
fun <T> withRetries(request: () -> T): T {
    for (attempt in 0 until MAX_RETRIES) {
        try {
            return request()
        } catch (error: RestClientResponseException) {
            if (!isRetryable(error.statusCode.value())) throw error
            Thread.sleep(
                retryDelay(attempt, error.responseHeaders?.getFirst(HttpHeaders.RETRY_AFTER)),
            )
        } catch (_: ResourceAccessException) {
            Thread.sleep(retryDelay(attempt, retryAfter = null))
        }
    }
    return request()
}

/** Too many requests and server errors may pass; other errors won't. */
internal fun isRetryable(status: Int) =
    status == HttpStatus.TOO_MANY_REQUESTS.value() || status >= 500

/**
 * The server's Retry-After in seconds if it sent one, else 2, 4, 8, … seconds.
 * A Retry-After given as a date falls back to the doubling delay.
 */
internal fun retryDelay(attempt: Int, retryAfter: String?): Duration =
    retryAfter?.toLongOrNull()?.let(Duration::ofSeconds) ?: Duration.ofSeconds(2L shl attempt)
