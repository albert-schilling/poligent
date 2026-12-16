package de.poligent.ingestion.http

import java.time.Duration

/** Lets one request through at a time, and at most one per interval. */
class Throttle(private val interval: Duration) {
    private var nextRequestAt = 0L

    @Synchronized
    fun <T> call(request: () -> T): T {
        val wait = nextRequestAt - System.nanoTime()
        if (wait > 0) Thread.sleep(Duration.ofNanos(wait))

        try {
            return request()
        } finally {
            nextRequestAt = System.nanoTime() + interval.toNanos()
        }
    }
}
