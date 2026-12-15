# Kotlin and Spring

The backend is Kotlin with Spring Boot and Spring AI ([ADR 0001](../adr/0001-kotlin-spring-ai-and-react.md)).

## Rules

- Gradle with the Kotlin DSL. Nx reads its tasks through the `@nx/gradle` plugin ([ADR 0002](../adr/0002-nx-with-gradle.md)).
- Spring Modulith implements the [modular monolith](modular-monolith.md). `ApplicationModules.verify()` checks the module boundaries in CI.
- The backend publishes an OpenAPI spec (springdoc-openapi) as the source of truth from [api](api.md). Clients generate their typed client from it.
- Tests live in `src/test/kotlin`, in the same package as the code they test, as Gradle expects. This is how "each folder holds its code and tests" from [general](general.md) applies here.
- Schema changes are Flyway migrations.
