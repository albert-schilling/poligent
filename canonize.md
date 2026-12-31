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

## Plain SQL with JdbcClient and upserts

- Status: open
- Source: docs/adr/0009-plain-sql-with-jdbcclient.md, docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Rules)
- Wording: Database access is plain SQL through Spring's `JdbcClient`, with Flyway as the only schema definition. Records from an external source are saved with `insert ... on conflict (source, source_id) do update ... returning id`, so saving twice is safe.

## Postgres arrays with JdbcClient

- Status: open
- Source: docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Findings)
- Wording: `JdbcClient` expands a `List` parameter into one parameter per element, as for `in (...)`. Bind a Postgres array column with a Kotlin `Array` (`list.toTypedArray()`).

## shadcn untouched, BEM with @apply for own components

- Status: open
- Source: docs/conventions/react.md
- Topic: react.md (Rules)
- Wording: Only for apps that use shadcn/ui or Tailwind; the canon doesn't prescribe either. shadcn components stay as the CLI writes them and are themed through token variables only. Own components use BEM classes built with `@apply` in a CSS file next to the component; one-off layout tweaks may stay utility classes. Tailwind v4 builds each CSS file on its own, so a component CSS file starts with `@reference` to the main stylesheet.

## Layer names, enforced by ArchUnit

- Status: open
- Source: docs/conventions/modular-monolith.md, apps/api/src/test/kotlin/de/poligent/LayersTest.kt
- Topic: modular-monolith.md (Rules), kotlin-spring.md (Rules)
- Wording: A class's name ends in its layer: `*Controller`, `*Service`, `*Repository`. Calls go down only. An ArchUnit test checks both, so a wrong name fails the build instead of waiting for review. Only rules about a layer with no classes yet may match nothing (`allowEmptyShould`), so a typo in a rule can't pass silently.

## Booleans start with a verb

- Status: open
- Source: docs/conventions/postgres.md
- Topic: postgres.md (Rules), replaces "Booleans read as statements without an `is_` prefix"
- Wording: Booleans start with a verb (`is_`, `has_`, `requires_`), so the name alone shows it is a yes or no: `is_key_document`, `requires_consent`. Without one, `key_document` reads like a reference and `struck_down` like a date.

## JdbcClient single-column lists are nullable in Kotlin

- Status: open
- Source: docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Findings)
- Wording: With strict nullability, `JdbcClient`'s `.query(String::class.java).list()` is a `List<String?>`. Map the column with a lambda (`.query { rs, _ -> rs.getString("name") }`) to get a `List<String>`.

## Spring AI token usage has one series per token type

- Status: open
- Source: docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Findings)
- Wording: Spring AI's `gen_ai.client.token.usage` counts input, output and total tokens as separate series of one meter, so summing it counts tokens twice. Filter by the tag `gen_ai.token.type`.

## WireMock loses POST bodies from the JDK client's HTTP/2 upgrade

- Status: open
- Source: docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Findings)
- Wording: With the JDK HTTP client, a POST over plain http asks to upgrade to HTTP/2, and WireMock then loses the request body or resets the stream. Most real servers ignore the upgrade. In WireMock tests of POST calls, add a `WireMockConfigurationCustomizer` that calls `http2PlainDisabled(true)`.

## Kotlin line limit of 100

- Status: open
- Source: .editorconfig, docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md
- Wording: Set `max_line_length = 100` in `.editorconfig`, shorter than IntelliJ's 120, so code reads without side scrolling.

## ktlint doesn't wrap comments or SQL

- Status: open
- Source: docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Findings)
- Wording: ktlint wraps code at the line limit but not comments or SQL in strings. Wrap those by hand.

## Module diagrams from the code

- Status: open
- Source: docs/conventions/modular-monolith.md
- Topic: modular-monolith.md
- Wording: A test writes Spring Modulith's `Documenter` diagrams to `docs/modules/`, and they are committed with the change, so the docs show the modules as the code has them.

## Spring Modulith's Documenter empties its folder

- Status: open
- Source: apps/api/src/test/kotlin/de/poligent/ModularityTest.kt
- Topic: kotlin-spring.md (Findings)
- Wording: Spring Modulith's `Documenter` deletes its output folder before writing, and renders only PlantUML (UML or C4), no Mermaid. Give it a folder of its own, set relative to the module, where Gradle runs tests.

## Code review before handing over

- Status: open
- Source: AGENTS.md
- Topic: general.md
- Wording: Before you hand over a change of more than one file or about 30 lines, run the `code-review` skill against the base branch. Fix the clear findings and list the judgement calls for the user.

## Spring AI request options drop the configured model

- Status: open
- Source: docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Findings)
- Wording: Options passed with a Spring AI Ollama embedding request replace the configured ones. Without a model they fall back to Spring AI's built-in default (`mxbai-embed-large`), not to `spring.ai.ollama.embedding.model`. Set the model in the request options too.

## Where evals live

- Status: open
- Source: docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md
- Wording: Evals, which score a model or prompt against real services, live in `src/test/kotlin/<base package>/eval`, tagged `eval`. The normal test task excludes the tag, and each eval runs through its own Gradle task. Move them to a source set of their own once they need their own dependencies or setup.

## Spring AI Mistral chat ignores the common base URL

- Status: open
- Source: docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Findings)
- Wording: Spring AI's Mistral chat properties set their own default base URL, which overrides `spring.ai.mistralai.base-url`. Set the EU endpoint on `spring.ai.mistralai.chat.base-url`.

## Spring AI starters turn on every model kind

- Status: open
- Source: docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Findings)
- Wording: Each Spring AI starter turns on every kind of model its provider has (Mistral: chat, embedding, moderation, OCR), and each wants an API key at startup. Pick the provider per kind with `spring.ai.model.<kind>`, and set the unused kinds to `none`.

## Reports as tagged tests

- Status: open
- Source: docs/conventions/kotlin-spring.md
- Topic: kotlin-spring.md (Rules)
- Wording: Reports, which write real data in a readable form for a person to check, are tagged `report` and run through their own Gradle task, like evals.

## Edit migrations until the first deploy

- Status: open
- Source: docs/conventions/postgres.md
- Topic: postgres.md (Rules)
- Wording: Until the first deploy, a schema change edits the migration that creates the table, so each table reads in one place. Then reset the local database.

## Docker base images by version and digest

- Status: open
- Source: apps/api/Dockerfile, apps/web/Dockerfile, .github/dependabot.yml, tools/node-version.test.mjs, docs/conventions/general.md, docs/conventions/github.md
- Topic: general.md (Dependencies), github.md (Dependabot)
- Wording: Each `FROM` in a Dockerfile names an exact version tag, at least 7 days old, and the digest of the multi-platform index (`node:26.15.0-slim@sha256:…`). A tag can be moved to another image, a digest can't. Dependabot updates both together. It can't tell nginx's stable line from mainline, so it ignores nginx minors and majors. A test compares the Node image's version with `.node-version`, which Dependabot doesn't update.
