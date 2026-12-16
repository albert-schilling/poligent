package de.poligent.ingestion.http

import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertTrue

class ThrottleTest {
    @Test
    fun `waits the interval between requests`() {
        val throttle = Throttle(Duration.ofMillis(100))
        val times = mutableListOf<Long>()

        repeat(2) { throttle.call { times += System.nanoTime() } }

        val gap = Duration.ofNanos(times[1] - times[0])
        assertTrue(gap >= Duration.ofMillis(100), "requests $gap apart")
    }
}
