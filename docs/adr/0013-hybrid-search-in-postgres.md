# Hybrid search with Postgres full-text search and rank fusion

Search ranks chunks twice, by meaning (pgvector) and by keywords (Postgres full-text search with the German configuration), and fuses both rankings with reciprocal rank fusion: each chunk scores 1 / (60 + rank) in each ranking it appears in. Both run in one SQL query on the `chunks` table ([ADR 0003](0003-postgres-pgvector-single-store.md)). The keyword search looks only for the legal terms of everyday words in the question, such as "geringfügige Beschäftigung" for "Minijob". The list lives in `Keywords.kt`. Chunks with the same keyword score are ranked by meaning. A question without such a word is searched by meaning only.

Embeddings miss passages whose wording is far from the question's: the exclusion of mini-jobs in the Aktivrente Bill speaks of "geringfügige Beschäftigungsverhältnisse nach § 8 Absatz 1 SGB IV", and the question of a "Minijob". Keywords find the exact legal terms on the list; embeddings find paraphrases.

## Considered Options

Only the first option was measured. If search turns out too weak, compare them in the retrieval eval, together with everyday words written by an LLM (#78).

- **Search all words of the question by keyword.** Tried first: common words like "Arbeitgeber" or "Vertrag" match hundreds of chunks and push the right ones out of the top 10. Verdict accuracy fell from 0.87 to 0.82, and two cases always found nothing.
- **Postgres synonym or thesaurus dictionaries.** They work inside the text search configuration, but need files in the database server's `tsearch_data` folder, so a custom Postgres image for Compose, CI and Testcontainers. Postgres ships only sample files, no German thesaurus, so the terms would still be ours to write. Adding the terms in our code keeps them in one reviewed file.
- **BM25 through an extension** (`pg_textsearch`, ParadeDB). Better ranking than `ts_rank_cd`, but another extension to install and keep up to date. Worth it if keyword ranking turns out to be the weak part.
- **A search engine outside Postgres** (OpenSearch, Meilisearch). A second store to keep in sync, against ADR 0003.
- **Weights other than 1 : 1.** RRF's usual constant and equal weights, until the retrieval eval shows a better mix.

## Consequences

- `chunks.search_vector` is a generated column with a GIN index, so it is always in step with the text.
- The list of legal terms is part of the scope ([project.md](../conventions/project.md#scope)): a new everyday word for a legal term goes there.
- The retrieval eval reports the semantic, the keyword and the combined ranking side by side.
