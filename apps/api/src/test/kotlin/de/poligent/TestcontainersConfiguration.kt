package de.poligent

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

/** Starts the same Postgres with pgvector that compose.yaml runs. */
@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {
    @Bean
    @ServiceConnection
    fun postgres() = PostgreSQLContainer(
        DockerImageName.parse(POSTGRES_IMAGE).asCompatibleSubstituteFor("postgres"),
    )

    companion object {
        const val POSTGRES_IMAGE = "pgvector/pgvector:0.8.7-pg18"
    }
}
