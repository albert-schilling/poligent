# Handoff: #43 keyword search

From a local session on 2026-12-22, for a cloud session. Delete this file before the PR is merged.

## Where things stand

Branch `43-keyword-search`, commit "searches Key documents by legal terms as well as by meaning". Not yet a PR.

- Search fuses two rankings in one SQL query with reciprocal rank fusion: pgvector by meaning, and Postgres full-text search (German) on `chunks.search_vector`. See `KeyDocumentRepository.search` and ADR 0013.
- The keyword search looks only for the legal terms of everyday words in the question (`Keywords.kt`). Searching all words of the question was tried first and lost: accuracy 0.82.
- V2 is edited in place (nothing deployed). A local database needs `docker compose down -v`.
- `docs/presentation/retrieval.md` is the write-up for PM meeting 2 (Jan 6), as Marp slides.

Results (`snowflake-arctic-embed2`, Mistral Medium 3.5; retrieval 2026-12-19, relevance 2026-12-22 with 5 runs each on main and the branch):

|                  | Main (#27)   | This branch  |
| ---------------- | ------------ | ------------ |
| recall@10        | 0.56         | 0.60         |
| Verdict accuracy | 0.83 ± 0.035 | 0.88 ± 0.032 |
| Hard errors      | 10 of 145    | 5 of 145     |

The mini-job exclusion passage is at combined rank 9; the LLM sees 10 passages. It is right 5 of 5. The other 5 hard errors are the retail fixed-term case, failing on main too: #73.

## Review done

Code review (standards and spec) ran; all clear findings are fixed. Two judgement calls:

1. Add the Bill's compound "geringfügige Beschäftigungsverhältnisse" to the list: done, evals rerun.
2. The eval and one test inject `KeyDocumentService` to choose a `Ranking`; `KeyDocumentApi` offers only the combined search. Recommended: keep. The user hasn't answered yet.

Known, accepted: `Ranking.SEMANTIC` still runs the keyword CTE (cheap); Postgres logs a NOTICE for an empty keyword query.

## Next

1. The user reviews the branch, then answers judgement call 2.
2. On approval: open a PR with the `pr` skill template, watch CI, merge with `gh pr merge N --rebase`.
3. Then #39 (Effect extraction), then #40 (matching and ranked Procedure list). Also open: #9, #45, #46, #38.
4. Midterm on Jan 8: live demo of profile → question → cited answer, plus eval scores.

## Working with the user

- Commit, push, PR and merge only when the user approves each one.
- Present judgement calls one at a time, each with a recommendation.
- Never touch the user's staged files or `NOTES.md`; never run a broad `git reset`.
- Keep the next commit message in `commit.md` at the repo root (git-excluded).
- Explain Kotlin and Spring with TypeScript comparisons; the user is new to them.
- The evals need Docker, Ollama with `snowflake-arctic-embed2` and `MISTRAL_API_KEY`. A cloud session likely has none of these: ask the user to run them locally.
