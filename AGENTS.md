# AGENTS

## Responses

Keep responses short: the answer, the key facts and what you need from the user.

## Implementing

- Before implementing, search the web for the current versions and docs of the libraries involved.
- Keep the suggested commit message up to date in `commit.md` at the repo root (git-excluded, no Co-Authored-By line). The user reviews and commits.

## Conventions

Before creating files, naming things, adding projects or changing API types, read `docs/conventions.md`.

- **English first.** Use English terms in code and docs. Add the German or DIP original in brackets or quotes only where it helps, for example Subject area ("Sachgebiet"). The glossary lists the aliases.
- **Data model.** Every schema change (Flyway migration) updates `docs/data-model.md` and its diagram in the same change.
- **LLM telemetry.** Every LLM and embedding call records its duration, model, input tokens, output tokens and cached input tokens (plus reasoning tokens where the model reports them) as metrics and span attributes, so costs and latency show up in Grafana.

## Pull requests

Every visible change gets before and after screenshots in its PR. Take them with Playwright.

## Agent skills

### Issue tracker

Issues live in GitHub Issues for `albert-schilling/poligent` (via the `gh` CLI). See `docs/agents/issue-tracker.md`.

### Triage labels

Default vocabulary: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` + `docs/adr/` at the repo root. See `docs/agents/domain.md`.
