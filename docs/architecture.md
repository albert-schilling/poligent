# Architecture

Status: draft. Only the skeleton exists: the backend in `apps/api` with three modules (`ingestion` backfills the labor-law Procedures of an Electoral term from DIP with the Scope rule, plus the text of their Key documents, and hands both to `legislation`. `legislation` stores the Procedures through its `LegislationApi` and maps DIP statuses to Legislative states. Through its `KeyDocumentApi`, it chunks the texts, embeds them with a local model in Ollama and searches them by meaning and by keywords. `assessment` answers `POST /api/assessments`: it finds passages through that search and asks Mistral for a Relevance assessment with cited passages.), Postgres, and the web app in `apps/web`, which shows whether the backend is up and can store the Profile in the browser's `localStorage`, though no screen uses it yet. It has query hooks for the Procedure list, a Procedure's detail and the chat, whose endpoints don't exist yet. `compose.yaml` starts all three, plus Ollama; nginx serves the web app and forwards backend calls. The rest is planned. Update this file in the same change as anything that adds, removes or rewires a module, an external system or a data flow. The ADRs in [docs/adr/](adr/) say why; this file shows how the system looks now.

## Overview

Everything runs in local Docker containers except the LLM API and the data sources ([ADR 0004](adr/0004-local-first-except-llm.md)). Embeddings run locally in Ollama ([ADR 0011](adr/0011-local-embeddings.md)). The LLM is Mistral on its EU endpoint ([ADR 0012](adr/0012-mistral-chat-in-the-eu.md)).

```mermaid
flowchart LR
    user([User])
    dip[(DIP API)]
    llm[Mistral API, EU]

    subgraph local [Local Docker]
        subgraph fe [Frontend: React + TanStack Router]
            ui[Procedure list, detail view, chat]
            profile[(Profile in the browser)]
        end

        subgraph be [Backend: Kotlin + Spring Boot, one deployable]
            ingestion[ingestion<br/>source clients, sync,<br/>scope rule, Scope classifier]
            legislation[legislation<br/>Procedures, state mapping,<br/>chunks, search,<br/>Effect extraction, matching]
            assessment[assessment<br/>chat, Relevance assessment]
        end

        db[(Postgres + pgvector)]
        ollama[Ollama<br/>embedding model]

        subgraph obs [Grafana stack]
            otel[OpenTelemetry Collector]
            store[Prometheus, Tempo, Loki]
            grafana[Grafana]
        end
    end

    user --> ui
    ui --- profile
    ui -- "REST and SSE (OpenAPI)" --> be
    ingestion -- "HTTPS, daily, about 1 request per second" --> dip
    ingestion -- "Kotlin API call" --> legislation
    assessment -- "search API" --> legislation
    ingestion --> db
    legislation --> db
    ingestion -- classify --> llm
    legislation -- extract --> llm
    legislation -- "embed chunks and questions" --> ollama
    assessment -- chat --> llm
    be -- OTLP --> otel
    fe -- "OTLP HTTP" --> otel
    otel --> store --> grafana
```

In development, a simulation in the browser answers the requests whose endpoints the backend doesn't have yet: the Procedure list, a Procedure's detail and the chat. It matches the Profile against invented sample data. Production builds don't contain it ([conventions](conventions/web.md#simulated-api)).

```mermaid
flowchart LR
    hooks[Query hooks]
    simulation["Simulation (MSW)<br/>matching, sample Procedures"]
    backend[Backend]

    hooks -- "POST /api/procedures/…, /api/chat<br/>in the dev server, tests and stories" --> simulation
    hooks -- "other requests in the dev server,<br/>every request in production" --> backend
```

## Modules

The backend is a modular monolith ([ADR 0005](adr/0005-modular-monolith-with-spring-modulith.md)). Each module owns its tables ([data model](data-model.md)). Modules call each other only through public Kotlin interfaces or events, and `ApplicationModules.verify()` checks this in CI.

`ModularityTest` draws the modules and their dependencies as PlantUML diagrams in [modules/](modules/), from the code. It rewrites them on every test run, so commit them with the change. The VS Code PlantUML extension shows them.

| Module        | Does                                                                                                                                                                                               | Talks to                    |
| ------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------- |
| `ingestion`   | Syncs sources daily, applies the scope rule and the Scope classifier, and translates source data into our model. One client per source.                                                            | DIP, LLM API, `legislation` |
| `legislation` | Stores Procedures and their documents, maps Legislative states, chunks and embeds Key documents, extracts Effects, matches Profiles, and offers search. Publishes an event for each Status change. | LLM API, Ollama             |
| `assessment`  | Runs the chat and the Relevance assessment for a Profile. Stores nothing.                                                                                                                          | `legislation`, LLM API      |

## Flows

**Daily sync.** `ingestion` asks DIP for everything changed since the last run, keeps its own ID list up to date, and decides which Procedures are labor law. It hands those to `legislation`, which stores them and maps the Legislative state. `ingestion` then asks `legislation` which Key documents still lack their text, fetches it from DIP and hands it over. `legislation` chunks and embeds it, and extracts Effects. Details are in [dip-ingestion.md](research/dip-ingestion.md).

**Procedure list.** The frontend sends the Profile in the body of a `POST` request; the backend doesn't store it. `legislation` matches it against the Affected groups ([ADR 0008](adr/0008-normalized-affected-groups.md)) and returns the Procedures ranked by Match and Impact level.

**Chat.** The frontend sends the question and the Profile. `assessment` finds Procedures and chunks through `legislation`'s search (structured, semantic and keyword search in one query, [ADR 0003](adr/0003-postgres-pgvector-single-store.md), [ADR 0013](adr/0013-hybrid-search-in-postgres.md)), asks the LLM for a Relevance assessment with cited passages, and streams the answer back over SSE.

**Telemetry.** Backend and frontend send metrics, traces and logs to the Collector ([ADR 0006](adr/0006-grafana-observability-stack.md)). One trace runs from the click in the browser to the LLM call. Every LLM call records its duration and token usage.
