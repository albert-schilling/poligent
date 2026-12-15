# Kotlin and Spring

The backend is Kotlin with Spring Boot and Spring AI ([ADR 0001](../adr/0001-kotlin-spring-ai-and-react.md)).

## Rules

- Gradle with the Kotlin DSL. Nx reads its tasks through the `@nx/gradle` plugin ([ADR 0002](../adr/0002-nx-with-gradle.md)).
- Spring Modulith implements the [modular monolith](modular-monolith.md). `ApplicationModules.verify()` checks the module boundaries in CI.
- The backend publishes an OpenAPI spec (springdoc-openapi) as the source of truth from [api](api.md). Clients generate their typed client from it.
- Tests live in `src/test/kotlin`, in the same package as the code they test, as Gradle expects. This is how "each folder holds its code and tests" from [general](general.md) applies here.
- Schema changes are Flyway migrations.
- Gradle itself runs on the toolchain's Java version, pinned with `./gradlew updateDaemonJvm --jvm-version=<n>`. Otherwise it runs on whatever Java is on the PATH.
- `gradle.properties` sets `org.gradle.configuration-cache=true`, so repeated builds skip the configuration phase.

## Findings

- `@nx/gradle` names projects by their Gradle path (`:apps:api`). Include the Gradle project under a short name (`include("api")` with `projectDir` set), and give it a `project.json` with `name` and tags, like any other Nx project.
- The VS Code Kotlin and Java extensions compile into `bin/` next to `src/`, and `git add -A` picks it up. `.gitignore` lists `bin/`.
- VS Code uses Kotlin by JetBrains (`jetbrains.kotlin-server`) and Gradle for Java. Java and Kotlin by IntelliJ IDEA needs a paid subscription and overlaps with Red Hat's Java extension, which a Kotlin-only backend doesn't need. `.vscode/extensions.json` lists the recommended and unwanted extensions.
