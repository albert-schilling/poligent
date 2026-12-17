# AGENTS

## Responses

Keep responses short: the answer, the key facts and what you need from the user.

## Implementing

- Before implementing, search the web for the current versions and docs of the libraries involved.
- Before you hand over a change of more than one file or about 30 lines, run the `code-review` skill against the base branch. Fix the clear findings and list the judgement calls for the user.
- Keep the suggested commit message up to date in `commit.md` at the repo root (git-excluded, no Co-Authored-By line). The user reviews and commits.

## Conventions

- Read `docs/conventions/general.md` before you write code, docs or config, file an issue or open a PR.
- Read `docs/conventions/project.md` before you name things, touch personal data or add an LLM call.
- Read `docs/conventions/github.md` before you change CI workflows or Dependabot.
- Read `docs/conventions/nx-monorepo.md` before you add a project or change Nx config.
- Read `docs/conventions/pnpm.md` before you add or update a JavaScript dependency.
- Read `docs/conventions/modular-monolith.md` before you add or change a backend module.
- Read `docs/conventions/kotlin-spring.md` before you write backend code.
- Read `docs/conventions/postgres.md` before you write a migration or a query.
- Read `docs/conventions/api.md` before you change an API type or endpoint.
- Read `docs/conventions/typescript.md` before you write TypeScript.
- Read `docs/conventions/react.md` before you write React components.
- Read `docs/conventions/web.md` before you change the web app's build, routes or e2e tests.

## Always, in the same change

- **Data model.** Every schema change (Flyway migration) updates `docs/data-model.md` and its diagram.
- **Architecture.** Every change that adds, removes or rewires a module, an external system or a data flow updates `docs/architecture.md` and its diagram.
- **Canon.** Every new or changed convention (in `docs/conventions/`, `AGENTS.md` or a tool config) that could help other repos gets an item in `canonize.md`, in the format the `canonize` skill describes.

## Agent skills

### Issue tracker

Issues live in GitHub Issues for `albert-schilling/poligent` (via the `gh` CLI). See `docs/agents/issue-tracker.md`.

### Triage labels

Default vocabulary: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` + `docs/adr/` at the repo root. See `docs/agents/domain.md`.
