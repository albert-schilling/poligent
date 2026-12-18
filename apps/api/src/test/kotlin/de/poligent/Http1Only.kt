package de.poligent

import com.github.tomakehurst.wiremock.core.WireMockConfiguration
import org.wiremock.spring.ConfigureWireMock
import org.wiremock.spring.WireMockConfigurationCustomizer

/**
 * Java's HTTP client asks to upgrade plain HTTP to HTTP/2, and WireMock then loses the request
 * body.
 * Most real servers ignore the upgrade and answer with HTTP/1.1, so WireMock does the same here.
 */
class Http1Only : WireMockConfigurationCustomizer {
    override fun customize(configuration: WireMockConfiguration, options: ConfigureWireMock) {
        configuration.http2PlainDisabled(true)
    }
}
