# Canonize from poligent

Since 8c8224d (last canon update).

## Spring Boot picks Apache HttpClient from test libraries

- Status: open
- Source: apps/api/src/main/resources/application.yaml, docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Findings)
- Wording: Spring Boot picks the HTTP client library from the classpath, Apache HttpClient first. Test libraries such as WireMock bring Apache HttpClient, which retries 429 and 503 on its own, so tests run another client than production. Pin the client with `spring.http.clients.imperative.factory`, and test HTTP clients with `@SpringBootTest`: `@RestClientTest` skips that setting.

## ktlint with the Kotlin coding conventions

- Status: open
- Source: .editorconfig, apps/api/build.gradle.kts, apps/api/project.json, lefthook.yml, docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Rules)
- Wording: ktlint formats and lints Kotlin through its Gradle plugin (`org.jlleitschuh.gradle.ktlint`), with the Kotlin coding conventions as style: `.editorconfig` sets `ktlint_code_style = intellij_idea`, a line limit of 120 and trailing commas where things are declared. The Nx `lint` target runs `ktlintCheck`, and the pre-commit hook runs `ktlintFormat`.

## The ktlint Gradle plugin's default ktlint is too old

- Status: open
- Source: apps/api/build.gradle.kts, docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Findings)
- Wording: The ktlint Gradle plugin defaults to an old ktlint (1.5), which fails with "Extensions storage is not registered" on Kotlin 2.4. Set `ktlint { version = ... }` to a current ktlint.

## Test constructors without @Autowired

- Status: open
- Source: apps/api/src/test/resources/junit-platform.properties, docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Rules)
- Wording: Tests take Spring beans as plain constructor parameters: `src/test/resources/junit-platform.properties` sets `spring.test.constructor.autowire.mode=all`, so no `@Autowired`.

## HTTP clients get timeouts

- Status: open
- Source: apps/api/src/main/resources/application.yaml, docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Rules)
- Wording: HTTP clients get connect and read timeouts (`spring.http.clients.connect-timeout`, `read-timeout`). Spring Boot sets none, so a hanging server blocks forever.

## Generic terms, local names once in the glossary

- Status: open
- Source: docs/conventions/project.md
- Topic: general.md (Rules)
- Wording: Code, database and docs use generic English terms, also for local institutions (Parliament, not Bundestag). The glossary gives the local name once, so no other place repeats it in brackets.
