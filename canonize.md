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

## State from outside React

- Status: open
- Source: docs/conventions/react.md
- Topic: react.md (Rules)
- Wording: State whose source is outside React, such as `localStorage`, lives in a small store read through one hook with `useSyncExternalStore`, or in a Zustand store. In an own store, the snapshot must be the same object until the data changes, so parse stored text only when it differs from the last text read. The `storage` event reports changes from other tabs only; its key is null after `localStorage.clear()`. Stored data carries a schema version. A schema change that breaks stored data comes with a migration step, so users never enter it again. The steps are one list, and the current version is derived from its length.

## Stories as component docs and tests

- Status: open
- Source: docs/conventions/react.md
- Topic: react.md (Stories)
- Wording: Every component outside the route files has stories for the states a user can see, in `<name>.stories.tsx` next to it, written with CSF 4 factories. Storybook's Vitest addon runs each story as a test, with `a11y.test: "error"`, so an accessibility violation fails it. A story whose content arrives later has a `play` function that waits for it, or the check may see only the loading state.

## Stories in their own Vitest project

- Status: open
- Source: apps/web/vite.config.ts, docs/conventions/web.md
- Topic: web.md
- Wording: Stories run in their own Vitest project next to the unit tests, inside the same `test` target. Set `browser` once in the root `test` config and let both projects inherit it with `extends: true`. Passing one object to both fails with "project name … was already defined", because Vitest writes into it.

## Test helpers in their own folder

- Status: open
- Source: .oxlintrc.json, docs/conventions/web.md
- Topic: web.md
- Wording: Helpers for tests and stories live in `src/testing/`, not in `lib/`, where they look like app code. App code never imports them: an oxlint override with `no-restricted-imports` on `#/testing/*` checks this for everything but tests, stories and the folder itself.

## MSW in Storybook without the addon

- Status: open
- Source: apps/web/.storybook/preview.tsx, docs/conventions/web.md
- Topic: web.md (Findings)
- Wording: `msw-storybook-addon` supports MSW 2 only. With MSW 3, start `setupWorker` in the preview's `beforeAll` and reset its handlers after each story. Set `docs.story.inline: false`, so each story on a docs page has its own iframe and handlers; the controls there then no longer change the story.

## WCAG 2.2 rules in Storybook

- Status: open
- Source: apps/web/.storybook/preview.tsx
- Topic: web.md (Findings)
- Wording: axe leaves out the WCAG 2.2 rules by default. List the tags in `a11y.options.runOnly`, including `wcag22aa` and `best-practice`.

## Storybook telemetry

- Status: open
- Source: docs/conventions/web.md
- Topic: web.md (Findings)
- Wording: Storybook sends a first telemetry event before it reads `main.ts`. Besides `core.disableTelemetry: true`, pass `--disable-telemetry` to `storybook dev` and `storybook build`. `--no-version-updates` stops the update check of `storybook dev`.

## Import the Storybook preview through `imports`

- Status: open
- Source: apps/web/package.json, docs/conventions/typescript.md
- Topic: typescript.md (Imports)
- Wording: Stories import the preview as `#.storybook/preview.tsx`, mapped in the `imports` field: `"#.storybook/*": "./.storybook/*"`.

## Storybook types with pnpm

- Status: open
- Source: apps/web/tsconfig.json, docs/conventions/typescript.md
- Topic: typescript.md (Findings)
- Wording: With pnpm and `declaration: true`, stories fail with TS2883 (the inferred type can't be named) unless the project loads a type of the `storybook` package. Add `storybook/test` to `types` in the tsconfig, and include `.storybook/**/*`: a bare `.storybook` matches nothing.

## Translation files per domain, keys by content

- Status: open
- Source: docs/conventions/react.md
- Topic: react.md (Translations)
- Wording: Translations are JSON, one file per domain or entity and language, and each file is an i18next namespace. Texts that only concern the UI, such as confirm and cancel, go in `ui.json`. Keys are snake_case and name the content, not where the UI uses it (`non_matching`, not `list.empty.title`). The key for the value of an enum is the value in lower case, through a small helper that returns `Lowercase<T>`, so a value without a text fails the type check. Terms are written as in the middle of a sentence and capitalized where they stand alone, with a small i18next post-processor (`t("retired", { postProcess: CAPITALIZE })`); whole sentences and button texts are written as shown. JSON gives typed keys but no check of variables or of a plural's `count`, so a unit test compares the keys and variables of all languages. The post-processor takes the language from `options.lng`: `translator.language` is the one of the instance, also in `getFixedT("en")`. i18next only logs a warning for an unknown post-processor, so its name is a constant.

## i18next with snake_case keys

- Status: open
- Source: apps/web/src/i18n/create-i18n.ts, docs/conventions/react.md
- Topic: react.md (Translations)
- Wording: i18next separates plurals and contexts with `_`, so with snake_case keys the type check accepts `reason` when only `reason_other` exists, and the UI shows the raw key. Set `pluralSeparator` and `contextSeparator` to `__`, in the options and in `CustomTypeOptions`. Set `defaultNS` in both to a namespace that exists: otherwise `useTranslation()` without a namespace accepts any key.

## Storybook toolbar globals on docs pages

- Status: open
- Source: docs/conventions/web.md
- Topic: web.md (Findings)
- Wording: Toolbar globals, such as the language, don't reach stories in their own iframe on a docs page (`docs.story.inline: false`). A story with its own `globals` shows them there too, but then ignores the toolbar.

## Browser tests in a time zone west of UTC

- Status: open
- Source: apps/web/vite.config.ts
- Topic: web.md
- Wording: Browser tests run in a time zone west of UTC, set through Playwright's `timezoneId` (in Vitest: `playwright({ contextOptions: { timezoneId: "America/New_York" } })`). CI runs in UTC, where a test can't see that a date without a time shows the day before.

## Nx conformance enforces the module boundaries

- Status: open
- Source: nx.json, package.json, docs/conventions/nx-monorepo.md
- Topic: nx-monorepo.md (Rules), replaces "The Nx module boundaries rule in `.oxlintrc.json` enforces it"
- Wording: `@nx/conformance` enforces the `type:` and `scope:` tags with its rule `enforce-project-boundaries` in `nx.json`. `nx conformance:check` runs in `validate:repo`.

## Every Nx project needs both tags

- Status: open
- Source: nx.json, docs/conventions/nx-monorepo.md
- Topic: nx-monorepo.md (Rules)
- Wording: Every project but the Gradle root gets a `type:` and a `scope:` tag, not only the TypeScript ones: `@nx/conformance` checks every edge of the project graph, also Gradle's and those from `implicitDependencies`. A backend that every client calls is `scope:shared`.

## Boundary constraints ask for a type and a scope

- Status: open
- Source: nx.json, docs/conventions/nx-monorepo.md
- Topic: nx-monorepo.md (Findings)
- Wording: With one constraint per tag, a project with one known tag passes unchecked for the other. So every constraint asks for a known type and a known scope: `"allSourceTags": ["scope:web", "/^type:(app|lib|tool|e2e)$/"]`. A project with a missing or unknown tag then fails once it has a dependency or something depends on it.

## A new client goes into every scope pattern

- Status: open
- Source: nx.json, docs/conventions/nx-monorepo.md
- Topic: nx-monorepo.md (Rules)
- Wording: A new client goes into both scope patterns of the boundary constraints, the one for `app`, `lib` and `tool` and the one for `e2e`, and gets its own `scope:` constraint. Without the pattern, its type goes unchecked and nothing reports it.

## Tag the Gradle root project

- Status: open
- Source: nx.json, project.json, docs/conventions/nx-monorepo.md
- Topic: nx-monorepo.md (Findings)
- Wording: The Gradle root project has the root `.`, so Nx counts files that lie in no other project towards it, such as scripts directly in `tools/`. Don't exclude it from the boundary rule. Tag it `type:root` in a root `project.json`, and give it a constraint that allows `scope:shared` only, which covers its edge to the backend.

## Conformance result file

- Status: open
- Source: nx.json, docs/conventions/nx-monorepo.md
- Topic: nx-monorepo.md (Findings)
- Wording: `@nx/conformance` writes its result to `dist/conformance-result.json` by default. Set `outputPath: false` when nothing reads the file.

## No boundaries check through oxlint

- Status: open
- Source: docs/conventions/nx-monorepo.md
- Topic: nx-monorepo.md (Findings)
- Wording: The oxlint plugin `@nx/oxlint/boundaries-plugin` is experimental, brings in ESLint packages and skips the check when Nx's cached project graph is missing. Use `@nx/conformance` instead.

## Docker base images by version and digest

- Status: open
- Source: apps/api/Dockerfile, apps/web/Dockerfile, .github/dependabot.yml, tools/node-version.test.mjs, docs/conventions/general.md, docs/conventions/github.md
- Topic: general.md (Dependencies), github.md (Dependabot)
- Wording: Each `FROM` in a Dockerfile names an exact version tag, at least 7 days old, and the digest of the multi-platform index (`node:26.15.0-slim@sha256:…`). A tag can be moved to another image, a digest can't. Dependabot updates both together. It can't tell nginx's stable line from mainline, so it ignores nginx minors and majors, and it ignores JDK majors, because the build toolchain and the CI setup have to change with them. A test compares the Node image's version with `.node-version`, which Dependabot doesn't update.

## Hand-written API types until the endpoint exists

- Status: open
- Source: docs/conventions/api.md
- Topic: api.md (Rules)
- Wording: While the backend lacks an endpoint, the client may write its types by hand, in one module per feature, shared by the app and the simulated API so that a mismatch fails the type check. The generated types replace the module once the endpoint exists.

## Simulated API in the dev server, tests and stories

- Status: open
- Source: apps/web/src/simulation/, apps/web/src/testing/msw-worker.ts, docs/conventions/web.md
- Topic: web.md (Rules)
- Wording: One set of MSW handlers answers endpoints the backend lacks, in the dev server, tests and stories. The app loads it with a dynamic import behind `import.meta.env.DEV`, so production builds drop it, and a lint rule bans other imports. Tests and stories switch to loading, error, empty and offline (`onlineManager.setOnline(false)`) with one function, reset after each.

## MSW logs request bodies

- Status: open
- Source: apps/web/src/simulation/start-simulation.ts, docs/conventions/web.md
- Topic: web.md (Findings)
- Wording: MSW logs each request with its body unless `quiet: true`. The warning about a request without a handler holds the body too, even with `quiet`; `onUnhandledFrame: "bypass"` (MSW 3) turns it off.

## MSW's service worker through its Vite plugin

- Status: open
- Source: apps/web/vite.config.ts, apps/web/.storybook/main.ts, docs/conventions/web.md
- Topic: web.md (Findings), replaces the item about `test-public/`
- Wording: The plugin from `msw/vite` serves `mockServiceWorker.js` to the dev server, Vitest and Storybook, so no copy is checked in. In its default mode, builds don't ship it. With `mode: "worker-only"` they do, unlike the docs say, which only the Storybook build needs.

## MSW can't stop while a handler never answers

- Status: open
- Source: apps/web/src/testing/msw-worker.ts, docs/conventions/web.md
- Topic: web.md (Findings)
- Wording: `worker.stop()` waits for running handlers, so a test with `delay("infinite")` hangs without a timeout when the fixture stops the worker. Let the handler wait for a promise that the reset resolves.

## No personal data in query keys

- Status: open
- Source: docs/conventions/react.md, apps/web/src/procedures/use-procedures.ts
- Topic: react.md (Rules)
- Wording: Query keys never hold personal data, because they show up in devtools and error messages. Use a counter that goes up with each change of the data, and read the data inside the `queryFn`. A hash can be guessed, and `crypto.randomUUID()` exists only on HTTPS and localhost. A counter starts again with each page load, so it needs a cache that lives in memory only.

## Streamed answers with an explicit end

- Status: open
- Source: docs/conventions/api.md, docs/conventions/react.md, apps/web/src/chat/
- Topic: api.md (Rules), react.md (Rules)
- Wording: A streamed answer ends with an explicit event; without it, the answer was cut off and is an error. Its parts go into the query's own cache entry in a shape that shows they are incomplete, since TanStack Query keeps them as a success when the component unmounts midway.
