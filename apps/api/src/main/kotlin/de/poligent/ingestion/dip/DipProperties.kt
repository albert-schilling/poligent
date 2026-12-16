package de.poligent.ingestion.dip

import org.springframework.boot.context.properties.ConfigurationProperties
import java.net.URI
import java.time.Duration

/** How to reach the DIP API. */
@ConfigurationProperties("dip")
data class DipProperties(
    val baseUrl: URI,
    val apiKey: String,
    /** The least time between two requests. */
    val requestInterval: Duration,
)
