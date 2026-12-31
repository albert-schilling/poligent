# Project Brief: Poligent

Domain terms are defined in [GLOSSARY.md](GLOSSARY.md), and architectural decisions are recorded in [docs/adr/](docs/adr/).

## Purpose

Poligent is a portfolio project for AI engineering roles. It shows RAG, agentic workflows, prompt engineering and MLOps applied to a real, narrowly scoped problem.

## Core idea

Poligent tracks German federal **labor-law Procedures while they are still in progress**, not only laws that have already been enacted. It answers whether a Procedure may affect a person's **Profile**, and it is explicit about how uncertain that is: an open Legislative state means the outcome is not yet decided, and nothing it says is legal advice.

Existing tools, such as gesetze-im-internet.de and buzer.de, search enacted law. Tracking Procedures that are still in progress, matched to a person, is a use case those tools leave open, and it calls for an agentic pipeline instead of a single RAG lookup.

## Target user

Employees in Germany who want to know whether a labor-law bill still in parliament may affect them, and when. Hardly anyone tells them early: they usually hear of a law once it is enacted. The long-term vision is any citizen.

Companies are not the target user. Large firms already follow bills through lawyers, associations and monitoring services. Small employers are a possible later segment, but they need a different Profile and different answers.

## Success metrics

Scored on the test set in `eval/`. Verdict accuracy is the lead metric; the others are tracked but come second.

| Metric                         | Measured as                                                                                    | Target                                          |
| ------------------------------ | ---------------------------------------------------------------------------------------------- | ----------------------------------------------- |
| **Verdict accuracy** (lead)    | Share of cases whose Verdict matches the expected one exactly                                  | ≥ 80 %                                          |
| **Hard errors** (part of lead) | Share of cases where "relevant" and "not relevant" are swapped                                 | ≤ 5 %                                           |
| Grounding                      | Share of claims backed by a cited passage that supports them (LLM judge, spot-checked by hand) | ≥ 95 %                                          |
| No false alarms                | Share of cases where nothing applies that get the "nothing found" answer                       | ≥ 90 %                                          |
| Coverage                       | Labor-law Procedures of Electoral term 21 loaded; share mapped to `UNKNOWN`                    | 100 % loaded, < 5 % `UNKNOWN`                   |
| Speed and cost                 | p95 time to a full answer; LLM cost per answer                                                 | < 10 s, < 2 cents (guesses, to check after #13) |

## Scope (v1)

- **In scope**: Procedures of type Gesetzgebung in Electoral term 21, limited to labor-law Procedures.
- **Planned for v1.5**: Procedures in the Subject area "Soziale Sicherung" (social security: pensions and benefits).
- **Idea for a later version**: broader effects of a Procedure, shown on its page, kept apart from matching and marked as an estimate. First from the bill's own impact section (compliance costs, other costs, effects on prices: "Erfüllungsaufwand", "Weitere Kosten", "Gesetzesfolgen"), quoted with sources. Later an LLM analysis of possible ripple effects, labelled as speculation.
- **Idea for v2.0 or later**: who shaped a bill. Who worked on it and who influenced it, as far as plenary protocols, the lobby register and other sources show it. Needs deep research into how bills are drafted, influenced and passed first.
- **Out of scope**: enacted-law paragraphs from gesetze-im-internet.de, ministry drafts (Referentenentwürfe), earlier Electoral terms, state, EU and international law, user accounts and notifications.

## Data source: DIP API

The DIP API is at `https://search.dip.bundestag.de/api/v1`, with its spec at `/openapi.yaml`. The facts below were checked against spec v1.5.

- **Authentication**: every request needs `Authorization: ApiKey <key>`, or the `?apikey=` query parameter. The public key can rotate.
- **Pagination**: cursor-based, with at most 100 items per page (10 for `*-text` endpoints). Paging is finished when the cursor stops changing.
- **Filters**:
  - `f.wahlperiode`, `f.vorgangstyp`.
  - `f.sachgebiet` and `f.deskriptor` combine with AND, so each value needs its own query.
  - `f.aktualisiert.start` supports incremental sync. There are no webhooks or change feeds.
- **Enactment data**: `verkuendung[]` and `inkrafttreten[]` are structured fields.
- **Free-text fields**: `beratungsstand` (the DIP status) and `sachgebiet` are free strings with no fixed list of values.
- **Full text**: available from `/drucksache-text`.
- **Rate limits**: none are published, so we poll conservatively.
- **Copyright**: Printed papers are official works (amtliche Werke). We may process them internally, but we only quote them briefly with a source and never alter them.

## Architecture

The backend is a modular monolith with three Spring Modulith modules: `ingestion`, `legislation` and `assessment` ([ADR 0005](docs/adr/0005-modular-monolith-with-spring-modulith.md)). The diagram and flows are in [docs/architecture.md](docs/architecture.md).

1. **Ingestion** (`ingestion` hands data to `legislation`): a scheduled job.
   - First it backfills the whole Electoral term. Then it runs a daily incremental sync.
   - DIP has no change events. The daily sync polls `/vorgang` and `/vorgangsposition` with `f.aktualisiert.start`, because a step update often doesn't update its Procedure's `aktualisiert`.
   - It fetches all Gesetzgebung Procedures of the term and selects labor-law Procedures locally, since the API can't filter on Central descriptors (`fundstelle` flag). The Scope classifier, an LLM step, checks the Procedures this rule rejects ([ADR 0007](docs/adr/0007-llm-scope-classifier-and-affected-groups.md)).
   - It diffs by DIP IDs: a new Procedure step is recorded as a Status change, and a changed known step is a silent correction.
   - DIP doesn't report deletions. A daily count check compares DIP's `numFound` with an index of all in-scope IDs. Only if the counts differ does it list all IDs to find deleted or missed ones.
   - The client sends one request at a time, about 1 per second, and backs off on 429 and 5xx errors.
   - Details are in [docs/research/dip-ingestion.md](docs/research/dip-ingestion.md).
   - It fetches the full text of Key documents. `legislation` chunks the text and embeds the chunks with a local model.
   - For each new Key document, `legislation` extracts the Effects with an LLM: whom the Procedure addresses (an Affected group of Criteria over Profile attributes), how, and a cited passage ([ADR 0007](docs/adr/0007-llm-scope-classifier-and-affected-groups.md), [ADR 0008](docs/adr/0008-normalized-affected-groups.md)).
2. **State mapping**: the DIP status is mapped to a Legislative state through a versioned, tested config.
   - Unmapped values become `UNKNOWN`.
   - A filled `verkuendung` always means `ENACTED`, and Entry into force dates are always shown.
3. **Chat**:
   - The backend retrieves Procedures and chunks using structured, semantic and keyword search together.
   - It produces a Relevance assessment against the Profile: a Verdict, its reasoning and the citations it relies on, with no numeric confidence.
   - Answers are grounded only in retrieved text, and there is an explicit "nothing found" answer.
   - Chat is multi-turn but not persisted.
   - Answers follow the UI language, and quotes stay in the German original.
4. **UI**:
   - A list of Procedures showing each one's Legislative state and a "changed since your last visit" highlight, by default only those that Match the Profile, ranked by Impact level, plus a detail view for each Procedure.
   - The chat cites Procedures, and a Procedure's detail view can open the chat about it.
   - The Profile is stored in the browser.

**Data model**: see [docs/data-model.md](docs/data-model.md). Each module owns its tables, and by default no module joins another module's tables.

## Stack

| Layer         | Choice                                                                                                                                                                                                                                                                                                              |
| ------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Monorepo      | Nx (pnpm, Gradle via `@nx/gradle`), see [ADR 0002](docs/adr/0002-nx-with-gradle.md)                                                                                                                                                                                                                                 |
| Frontend      | React, TanStack Router, TanStack Query, Vite, react-i18next (German and English); typed client generated from OpenAPI; shadcn/ui with Tailwind, BEM classes with `@apply` in our own components, see [ADR 0010](docs/adr/0010-shadcn-with-tailwind-and-bem.md)                                                      |
| Backend       | Kotlin with Spring Boot and Spring Modulith: REST with springdoc-openapi, SSE, `@Scheduled`, Flyway; see [ADR 0001](docs/adr/0001-kotlin-spring-ai-and-react.md)                                                                                                                                                    |
| AI            | Spring AI. Chat: Mistral Medium 3.5 on Mistral's EU endpoint ([ADR 0012](docs/adr/0012-mistral-chat-in-the-eu.md)). Embeddings: `snowflake-arctic-embed2` in Ollama, local ([ADR 0011](docs/adr/0011-local-embeddings.md))                                                                                          |
| Database      | PostgreSQL 18 or newer (for `uuidv7()`) with pgvector, see [ADR 0003](docs/adr/0003-postgres-pgvector-single-store.md)                                                                                                                                                                                              |
| Observability | Backend and frontend send metrics, traces and logs over OTLP to an OpenTelemetry Collector, which feeds Prometheus, Tempo and Loki, viewed in Grafana; see [ADR 0006](docs/adr/0006-grafana-observability-stack.md). Every LLM call records duration and token usage, including cached tokens, for cost and latency |
| Runtime       | Docker Compose, everything local except chat LLM calls; see [ADR 0004](docs/adr/0004-local-first-except-llm.md). On a Mac, a native Ollama embeds much faster ([README](README.md))                                                                                                                                 |
| CI            | GitHub Actions: `nx affected` lint, test and build; tests use Testcontainers and recorded DIP responses (WireMock); eval runs on manual trigger or PR label                                                                                                                                                         |

## Evaluation (`eval/`)

Built before the retrieval code and run with `nx eval`.

- **Retrieval**: 15–20 questions, each with the Procedures it should find, scored as Recall@k.
- **Scope classifier**: about 50 hand-labelled Procedures, scored as precision and recall against the Scope rule alone.
- **Effects**: about 10–15 hand-labelled Procedures, scored as precision and recall of the Effects and their Criteria, and every cited passage must exist verbatim in the Key document.
- **Relevance assessment**: 20–30 labelled (Profile, question, Procedure) → Verdict cases, scored as exact agreement and hard-error rate (see Success metrics).
- Each run writes a report file and sends its scores as metrics, shown on a Grafana dashboard.

## Next steps

- [x] Extend `tools/explore_dip_states.py` to also count `sachgebiet` and `deskriptor` values, then run it against Electoral term 21.
- [ ] Use those results to write the Scope rule values and the DIP status → Legislative state mapping. A draft is in [docs/research/dip-ingestion.md](docs/research/dip-ingestion.md).
- [ ] Set up the Nx monorepo, the Compose stack (Postgres with pgvector, OpenTelemetry Collector, Prometheus, Tempo, Loki, Grafana) and the Spring Boot and React skeletons. Check the current Spring AI and Spring Boot versions first.
- [x] Research modern headless React component libraries that work well with AI coding agents, then pick one: shadcn/ui with Tailwind.
- [ ] Research whether an MCP server makes sense for Poligent. A first evaluation is in [docs/research/mcp.md](docs/research/mcp.md).
- [ ] Build the eval set.
- [ ] Build the DIP client, with recorded fixtures for tests.
- [ ] Spike: in Grafana, check that a metric links to its trace (exemplars), a trace links to its logs, Spring AI spans show prompt and completion text, and one trace runs from the browser to the LLM call.
