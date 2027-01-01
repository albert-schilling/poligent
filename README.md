# Poligent

Poligent tracks German federal **labor-law legislation while it is still going through parliament** and answers one question: _could this affect me?_

You describe your situation once, for example as an employee working shifts or as a freelancer who is also a parent. Poligent then assesses the bills in progress in the German Parliament against that description. Each answer cites the official documents it relies on and states clearly how open the outcome still is.

> **Status:** design phase. See [PROJECT_BRIEF.md](PROJECT_BRIEF.md).

## How it works

1. **Ingest.** Poligent fetches labor-law bills from the [DIP API](https://dip.bundestag.de/über-dip/hilfe/api). It maps their raw status to a small set of legislative states and embeds the key documents.
2. **Retrieve.** It combines structured, semantic and keyword search over one Postgres + pgvector store.
3. **Match.** Once per bill, an LLM extracts whom it affects and how, with a cited passage. Your profile is matched against that in code, without an LLM: _yes_, _possibly_ or _no_.
4. **Assess.** In the chat, an LLM decides whether a bill is _relevant_, _possibly relevant_ or _not relevant_ for your profile. It must give its reasoning and cite the passages it relies on.

## Stack

| Layer         | Technology                                      |
| ------------- | ----------------------------------------------- |
| Frontend      | React, TanStack Router                          |
| Backend       | Kotlin, Spring Boot, Spring Modulith, Spring AI |
| Database      | PostgreSQL with pgvector                        |
| Observability | Grafana, Prometheus, Tempo, Loki, OpenTelemetry |
| Tooling       | Nx, Docker Compose                              |

Everything runs locally in Docker. The embedding model, `snowflake-arctic-embed2`, runs locally in Ollama. It was chosen by [a retrieval eval](eval/README.md#retrieval) against two other local models. The only external calls go to the DIP API and to Mistral's EU API, which runs the chat ([ADR 0012](docs/adr/0012-mistral-chat-in-the-eu.md)).

## Run

Copy [.env.example](.env.example) to `.env` and add a Mistral API key.

```sh
docker compose up --build                          # web app on localhost:8000; the first start downloads the embedding model (1.2 GB)
docker compose run --rm api --backfill=21          # loads the labor-law bills of Electoral term 21 from DIP
```

Once the backfill's log says how many Procedures it saved, stop it with Ctrl+C. Running it again updates them and embeds only new Key documents.

Ask a question for a Profile:

```sh
curl -s localhost:8000/api/assessments -H 'Content-Type: application/json' -d '{
  "question": "Ich bin Rentner und arbeite in Teilzeit weiter. Ändert sich etwas bei meinen Steuern?",
  "profile": { "employment": ["EMPLOYEE"], "retired": true, "workingTime": "PART_TIME" }
}'
```

The answer has a `verdict` (empty when nothing was found), a `reasoning` and `citations` with the quoted passage and its Printed paper.

Docker on a Mac can't use the GPU, so the first backfill embeds for over an hour. With [Ollama](https://ollama.com) installed on the Mac, it takes about 5 minutes: add `OLLAMA_BASE_URL=http://host.docker.internal:11434` to `.env` (see [.env.example](.env.example)).

Work on the web app's components in Storybook, on localhost:6006:

```sh
pnpm nx storybook web
```

Compare the stories with their committed screenshots, in a browser that runs in Docker ([how it works](docs/conventions/web.md#visual-tests)):

```sh
pnpm nx test-visual web     # fails when a story looks different
pnpm nx update-visual web   # accepts the new look; check the images before you commit them
```

## Docs

- [PROJECT_BRIEF.md](PROJECT_BRIEF.md) covers scope, architecture and next steps.
- [GLOSSARY.md](GLOSSARY.md) defines the domain terms.
- [docs/adr/](docs/adr/) records the architecture decisions.
- [docs/research/](docs/research/) holds research notes.
- [eval/](eval/README.md) holds the test sets, how to run the evals and their scores.

## Limitations

- **Not legal advice.** Poligent is an informational aid only.
- **Coverage:** federal law only. It does not cover state or EU law, or ministry drafts that have not yet reached parliament.
- **Completeness:** relevance is a best-effort LLM assessment. Poligent cannot promise that you will never miss a change that affects you.
- **Data:** your profile stays in your browser. Traces of your questions and profile are stored locally, in Tempo. Logs never contain them.
