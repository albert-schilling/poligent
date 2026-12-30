# Project

Rules only this repo has. Domain terms are in [GLOSSARY.md](../../GLOSSARY.md), decisions in [docs/adr/](../adr/).

## Language

- **English first.** Use generic English terms in code, database and docs, also for German institutions: Parliament, not Bundestag. The glossary gives the German name once, so other places don't repeat it in brackets.
- Code and comments are English, also for source data. Source names (for example DIP's `aktualisiert`) only appear as strings that address the source API, such as JSON field names and query parameters. Our types translate them (`updatedAt`, `source_updated_at`).

## Backend modules

- **References across modules.** `ingestion` refers to records by `(source, source_id)`, because that is all it knows. Other modules pass our own IDs that they got from `legislation`'s public API.

## Personal data

- The backend stores no personal data. The Profile lives in the browser and is only sent with a request, always in the body of a `POST`, never in the URL, because URLs end up in access logs and traces.
- Logs and metrics never contain the Profile or the user's questions. Traces do, through the prompt text, but only while they stay local ([ADR 0006](../adr/0006-grafana-observability-stack.md)).

## LLM calls

- Every LLM and embedding call records its duration, model, input tokens, output tokens and cached input tokens (plus reasoning tokens where the model reports them) as metrics and span attributes, so costs and latency show up in Grafana.
- Every stored LLM result records its `model` and `prompt_version`. Results that depend on the Profile attribute list also record its hash (`attributes_version`).

## Scope

The scope is federal labor law from Parliament, through DIP. Extending it (for example to social security or the states) means changing all of these places:

- `apps/api/src/main/resources/scope-rules.yaml`: Subject areas, Central descriptors and manual fixes.
- The system prompt in `RelevanceAssessmentService`, which names labor-law bills.
- [GLOSSARY.md](../../GLOSSARY.md): Labor-law procedure and Scope rule.
- `eval/relevance/cases.yaml`: cases for the new laws, and the "nothing found" cases, which depend on what is in scope.
- `Keywords.kt` in `legislation.document`: everyday words and the legal terms of the new laws.
- [PROJECT_BRIEF.md](../../PROJECT_BRIEF.md) and the README, which describe the scope.
