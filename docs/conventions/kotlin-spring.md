# Kotlin and Spring

The backend is Kotlin with Spring Boot and Spring AI ([ADR 0001](../adr/0001-kotlin-spring-ai-and-react.md)).

## Rules

- Gradle with the Kotlin DSL. Nx reads its tasks through the `@nx/gradle` plugin ([ADR 0002](../adr/0002-nx-with-gradle.md)).
- Spring Modulith implements the [modular monolith](modular-monolith.md). `ApplicationModules.verify()` checks the module boundaries in CI.
- The backend publishes an OpenAPI spec (springdoc-openapi) as the source of truth from [api](api.md). Clients generate their typed client from it.
- Tests live in `src/test/kotlin`, in the same package as the code they test, as Gradle expects. This is how "each folder holds its code and tests" from [general](general.md) applies here.
- Schema changes are Flyway migrations.
- Database access is plain SQL through Spring's `JdbcClient` ([ADR 0009](../adr/0009-plain-sql-with-jdbcclient.md)). Records from a source are saved with an upsert on `(source, source_id)` that returns our ID.
- Build logic worth a test is a plain Kotlin function in `buildSrc/src/main/kotlin`, with its test in `buildSrc/src/test/kotlin`. The build file only reads the input with `providers.fileContents`, so the configuration cache notices a change, and passes the result to the plugin. Gradle compiles `buildSrc` before every build but doesn't run its tests, so `validate:licenses` runs `./gradlew :buildSrc:check`. A Dockerfile that runs Gradle must copy `buildSrc`.
- Gradle itself runs on the toolchain's Java version, pinned with `./gradlew updateDaemonJvm --jvm-version=<n>`. Otherwise it runs on whatever Java is on the PATH.
- `gradle.properties` sets `org.gradle.configuration-cache=true`, so repeated builds skip the configuration phase.
- Tests take Spring beans as plain constructor parameters: `src/test/resources/junit-platform.properties` sets `spring.test.constructor.autowire.mode=all`, so no `@Autowired`.
- Evals, which score a model or prompt against real services, live in `src/test/kotlin/<base package>/eval`, tagged `eval`. The normal test task excludes the tag, and each eval runs through its own Gradle task. Move them to a source set of their own once they need their own dependencies or setup.
- Reports, which write real data in a readable form for a person to check, are tagged `report` and run through their own Gradle task, like evals.
- HTTP clients get connect and read timeouts (`spring.http.clients.connect-timeout`, `read-timeout`). Spring Boot sets none, so a hanging server blocks forever.
- ktlint formats and lints Kotlin through its Gradle plugin (`org.jlleitschuh.gradle.ktlint`), with the Kotlin coding conventions as style: `.editorconfig` sets `ktlint_code_style = intellij_idea`, a line limit of 100 and trailing commas where things are declared. The Nx `lint` target runs `ktlintCheck`, `:buildSrc:check` covers `buildSrc`, and the pre-commit hook runs `ktlintFormat`.

## Findings

- `@nx/gradle` names projects by their Gradle path (`:apps:api`). Include the Gradle project under a short name (`include("api")` with `projectDir` set), and give it a `project.json` with `name` and tags, like any other Nx project.
- The VS Code Kotlin and Java extensions compile into `bin/` next to `src/`, and `git add -A` picks it up. `.gitignore` lists `bin/`.
- VS Code uses Kotlin by JetBrains (`jetbrains.kotlin-server`) and Gradle for Java. Java and Kotlin by IntelliJ IDEA needs a paid subscription and overlaps with Red Hat's Java extension, which a Kotlin-only backend doesn't need. `.vscode/extensions.json` lists the recommended and unwanted extensions.
- Spring Boot picks the HTTP client library from the classpath, Apache HttpClient first. Test libraries such as WireMock bring Apache HttpClient, which retries 429 and 503 on its own, so tests run another client than production. Pin the client with `spring.http.clients.imperative.factory`, and test HTTP clients with `@SpringBootTest`: `@RestClientTest` skips that setting.
- The ktlint Gradle plugin defaults to an old ktlint (1.5), which fails with "Extensions storage is not registered" on Kotlin 2.4. Set `ktlint { version = ... }` to a current ktlint.
- ktlint wraps code at the line limit but not comments or SQL in strings. Wrap those by hand.
- `JdbcClient` expands a `List` parameter into one parameter per element, as for `in (...)`. Bind a Postgres array column with a Kotlin `Array` (`list.toTypedArray()`).
- With strict nullability, `JdbcClient`'s `.query(String::class.java).list()` is a `List<String?>`. Map the column with a lambda (`.query { rs, _ -> rs.getString("name") }`) to get a `List<String>`.
- Options passed with a Spring AI Ollama embedding request replace the configured ones. Without a model they fall back to Spring AI's built-in default (`mxbai-embed-large`), not to `spring.ai.ollama.embedding.model`. Set the model in the request options too.
- Spring AI's `gen_ai.client.token.usage` counts input, output and total tokens as separate series of one meter, so summing it counts tokens twice. Filter by the tag `gen_ai.token.type`.
- Spring AI's Mistral chat properties set their own default base URL, which overrides `spring.ai.mistralai.base-url`. Set the EU endpoint on `spring.ai.mistralai.chat.base-url`.
- Each Spring AI starter turns on every kind of model its provider has (Mistral: chat, embedding, moderation, OCR), and each wants an API key at startup. Pick the provider per kind with `spring.ai.model.<kind>`, and set the unused kinds to `none`.
- With the JDK HTTP client, a POST over plain http asks to upgrade to HTTP/2, and WireMock then loses the request body or resets the stream. Most real servers ignore the upgrade. In WireMock tests of POST calls, add a `WireMockConfigurationCustomizer` that calls `http2PlainDisabled(true)`.
- A script file applied with `apply(from = ...)` doesn't see the types of the plugins in the `plugins` block, so it can't configure them in the Kotlin DSL.
- Licensee matches a license by its URL and ignores the name when there is a URL. For a URL it doesn't know, add the URL with its SPDX ID to `urls` in `tools/allowed-licenses.json`: unlike an exception, it survives version updates. An artifact passes as soon as one of its licenses is allowed, because a POM can't say whether several licenses mean "and" or "or" (archunit passes with Apache-2.0, although its BSD license isn't listed). Don't run Licensee with `--quiet`, which hides the names of the packages that fail.
