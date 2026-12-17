package de.poligent.ingestion.http

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.ResourceAccessException
import java.time.Duration
import kotlin.test.assertEquals

class RetryTest {
    @Test
    fun `retries too many requests and server errors only`() {
        assertEquals(
            listOf(429, 500, 503),
            listOf(400, 401, 404, 429, 500, 503).filter(::isRetryable),
        )
    }

    @Test
    fun `waits as long as Retry-After says, else doubles from 2 seconds`() {
        assertEquals(Duration.ofSeconds(30), retryDelay(0, "30"))
        assertEquals(listOf(2L, 4L, 8L), (0..2).map { retryDelay(it, null).seconds })
        assertEquals(Duration.ofSeconds(2), retryDelay(0, "Wed, 21 Oct 2026 07:28:00 GMT"))
    }

    @Test
    fun `returns the result once a retry succeeds`() {
        var calls = 0

        val result = withRetries { if (++calls == 1) throw tooManyRequests() else "ok" }

        assertEquals("ok", result)
        assertEquals(2, calls)
    }

    @Test
    fun `retries network errors`() {
        var calls = 0

        val result =
            withRetries { if (++calls == 1) throw ResourceAccessException("timed out") else "ok" }

        assertEquals("ok", result)
    }

    @Test
    fun `throws other errors at once`() {
        var calls = 0

        assertThrows<HttpClientErrorException> {
            withRetries {
                calls++
                throw HttpClientErrorException(HttpStatus.UNAUTHORIZED)
            }
        }
        assertEquals(1, calls)
    }

    @Test
    fun `gives up after 4 retries`() {
        var calls = 0

        assertThrows<HttpClientErrorException> {
            withRetries {
                calls++
                throw tooManyRequests()
            }
        }
        assertEquals(5, calls)
    }

    private fun tooManyRequests() = HttpClientErrorException.create(
        HttpStatus.TOO_MANY_REQUESTS,
        "Too Many Requests",
        HttpHeaders().apply { set(HttpHeaders.RETRY_AFTER, "0") },
        ByteArray(0),
        null,
    )
}
