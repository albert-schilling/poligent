# Eval

Test sets to score Poligent against. The success metrics they feed are in [PROJECT_BRIEF.md](../PROJECT_BRIEF.md#success-metrics).

## Relevance assessment

[relevance/cases.yaml](relevance/cases.yaml) holds 29 cases for the chat's Relevance assessment, scored as Verdict accuracy and hard errors.

Status: draft. The expected answers still need a review by hand.

### Format

Each case has:

- `profile`: values for some [Profile attributes](../docs/research/profile-matching.md#profile-attributes-for-v1). They are grouped by category, as in the API. A missing attribute means unknown.
- `question`: what the user asks, in German or English.
- `procedure`: the Procedure the case is about, by its DIP ID.
- `expected`: the expected answer:
  - `RELEVANT`: the bill addresses someone with this Profile and question.
  - `NOT_RELEVANT`: the bill is about another group, or explicitly excludes this one.
  - `POSSIBLY_RELEVANT`: it depends on a fact that neither the Profile nor the question settles, for example whether the employer works on federal contracts.
  - `NOTHING_FOUND`: no labor-law Procedure covers the question. This is the "nothing found" answer, not a Verdict, and the case has no `procedure`.
- `passage`: the sentence in the Bill that supports the expected Verdict, with the Bill's Printed paper number. It is verbatim. Checks ignore line breaks and hyphens at line ends, which the PDF adds.

The Verdict is about whether the bill would affect the person, not whether it will pass. It counts only effects in the person's current or next life stage, not ones decades away. Otherwise every pension law would be relevant to everyone. A 30-year-old employee is not affected by a tax break for people working past the retirement age.

### How the cases were chosen

- **Procedures**: 12 of the 22 labor-law Procedures of term 21, as loaded on 2026-12-16. They cover enacted, passed, in-deliberation and introduced bills, government and opposition bills and a Federal Council bill, and different groups: pensioners, parents, researchers, students, job seekers and pupils.
- **Per Procedure**: one Profile the bill addresses. Where possible, one Profile it excludes, based on the bill's own text, such as mini-jobs, civil servants or the self-employed in the Aktivrente. And one where a missing fact makes it only possibly relevant. The excluded Profiles are the hard cases: answering "relevant" there is a hard error.
- **Nothing found**: labor topics people ask about that no Procedure of term 21 covers, checked against the titles and abstracts of all 22. A new bill can change that, so these cases are dated by the load above.
- **Language**: mostly German, as most users will ask, and a few English questions to check that answers follow the user's language.

### Running it

`RelevanceEval` asks every case through the Relevance assessment, with one chat model. It starts an empty database, loads term 21 from DIP, chunks and embeds every Key document, then sends each case's question and Profile to the model.

```sh
set -a && . ./.env && set +a    # MISTRAL_API_KEY
./gradlew :api:evalRelevance -Pmodel=mistral-medium-2604 -Pruns=3
```

It needs Docker, the internet, Ollama as for the [retrieval eval](#retrieval) and a Mistral API key. The read timeout is 120 s, since reasoning models think for a while. `-Pruns` asks every case that many times (default 1): the same question can get another answer, and single runs of the same code scored between 0.79 and 0.90. The report goes to `apps/api/build/reports/eval/`.

### Scores

- **Verdict accuracy**: share of cases whose answer is the expected one. "Nothing found" counts as an answer.
- **Hard errors**: relevant where the Bill excludes the person, or not relevant where it addresses them.
- **Cites the case's passage**: share of cases with a passage where a kept citation overlaps it. The answer can be right with another passage of the same bill.
- **Time**: per answer, search and LLM call together.

### Results

Run on 2026-12-18 on a MacBook with an M5, 29 cases, Mistral's EU endpoint, temperature 0.

| Model                              | Verdict accuracy | Hard errors | Cites the case's passage | Median time | Slowest |
| ---------------------------------- | ---------------- | ----------- | ------------------------ | ----------- | ------- |
| `mistral-medium-2604` (Medium 3.5) | 0.90             | 0           | 0.20                     | 3.5 s       | 7.7 s   |
| `mistral-large-4-0` (Large 4)      | 0.90             | 0           | 0.28                     | 29 s        | 61 s    |

With 29 cases, one case moves accuracy by 0.03. Both models are even and make no hard errors. Large 4 reasons before it answers and is about 8 times slower, over the 10 s target for every case. It tends to answer "relevant" where a missing fact makes it only possibly relevant (3 cases). Medium 3.5 more often left "relevant" without a verbatim quote, which grounding then lowered to "possibly relevant" (fixed by #41, below). Answers vary a little between runs even at temperature 0: an earlier Medium run scored 0.86 with 2 different cases wrong. Medium 3.5 stays ([ADR 0012](../docs/adr/0012-mistral-chat-in-the-eu.md)).

Few answers cite the exact passage of the case. As in the retrieval eval, the Bill often says the same thing in several places.

Since #41, the LLM cites sentences by number and our code copies them. Three runs each with Medium 3.5 on 2026-12-18:

|                          | Before #41 | #41     |
| ------------------------ | ---------- | ------- |
| Verdict accuracy         | 0.90       | 0.89    |
| Hard errors              | 0 of 87    | 3 of 87 |
| Cites the case's passage | 0.17       | 0.25    |
| Median time              | 3.1 s      | 2.2 s   |

All three hard errors call the mini-job pensioner relevant. Search doesn't find the exclusion of mini-jobs in the top 10 passages, so the model never sees it. Before #41, this case was right by luck. Better chunking (#27) and keyword search (#43) should fix it.

## Retrieval

`RetrievalEval` scores how well search finds the passage of each case that has one, with one embedding model. It starts an empty database, loads term 21 from DIP, chunks and embeds every Key document with the model, then asks each case's `question` through search.

It embeds all Key documents of the term, not only those of the cases, so the other Procedures compete as they will in the chat.

```sh
./gradlew :api:evalRetrieval -Pmodel=snowflake-arctic-embed2
```

It needs Docker, the internet for DIP, and Ollama on `localhost:11434` (set `SPRING_AI_OLLAMA_BASE_URL` for another one; Compose sets the same property from `OLLAMA_BASE_URL`). The models are `snowflake-arctic-embed2`, `bge-m3` and `qwen3-embedding:4b`, each with the query prefix its makers recommend. qwen3 is cut to 1024 dimensions to fit `chunks.embedding`. The report goes to `apps/api/build/reports/eval/`.

### Scores

- **recall@5, recall@10**: share of cases whose passage is in a returned chunk, among the top 5 or 10. Line breaks and hyphens at line ends don't count. A passage split across two chunks is a miss.
- **MRR**: the mean of 1 / rank of that chunk, 0 if it is not in the top 10.
- **Procedure in top 5**: share of cases where a top-5 chunk belongs to the case's Procedure. This is what the chat needs: the right Procedure, even if another sentence of its Key documents answers the question.

The passage scores are strict. Each case names one sentence, but a Bill often says the same thing in several places, and a chunk without that exact sentence can still answer the question. Three misses checked by hand show this: their top chunks all came from the right Bill, and for the job seeker question the third one answers it in other words.

### Results

Run on 2026-12-17 on a MacBook with an M5, with a native Ollama 0.40.23 on the GPU: 2,406 chunks of 37 Key documents, 25 cases.

| Model                     | recall@5 | recall@10 | MRR  | Procedure in top 5 | Embed corpus | Median search |
| ------------------------- | -------- | --------- | ---- | ------------------ | ------------ | ------------- |
| `snowflake-arctic-embed2` | 0.40     | 0.52      | 0.21 | 1.00               | 3 min        | 42 ms         |
| `bge-m3`                  | 0.44     | 0.52      | 0.25 | 0.96               | 4 min        | 44 ms         |
| `qwen3-embedding:4b`      | 0.24     | 0.44      | 0.18 | 1.00               | 62 min       | 258 ms        |

The median search time includes embedding the question and the database query. With 25 cases, one case moves recall by 0.04. `snowflake-arctic-embed2` and `bge-m3` are even: both find the right Procedure for all or all but one question, and the exact passage for about half of them. `bge-m3` is one case ahead on recall@5 and slightly ahead on MRR.

`qwen3-embedding:4b` finds the right Procedure as reliably but the exact passage less often, and embeds about 19 times slower, which on a CPU in Docker means many hours. No model wins clearly, so `snowflake-arctic-embed2` stays ([ADR 0011](../docs/adr/0011-local-embeddings.md)). The passage scores leave room for better chunking (#27).

With chunks along the headings (#27), run on 2026-12-18 with `snowflake-arctic-embed2`: 2,654 chunks, no passage split across two chunks.

| Chunker        | recall@5 | recall@10 | MRR  | Procedure in top 5 |
| -------------- | -------- | --------- | ---- | ------------------ |
| Word count     | 0.40     | 0.52      | 0.21 | 1.00               |
| Along headings | 0.44     | 0.56      | 0.24 | 1.00               |

recall@5 and recall@10 each gain one case. The exclusion of mini-jobs in the Aktivrente Bill is still not in the top 10: the question speaks of a "Minijob", the Bill of "geringfügige Beschäftigung". Keyword search with synonyms (#43) is meant for that. The relevance eval with these chunks, three runs with Medium 3.5: Verdict accuracy 0.87 (runs 0.90, 0.83, 0.90), the same 3 hard errors of 87 answers on the mini-job case, and the case's passage cited in 0.24. Against #41's 0.89, the student assistant and the job seeker are now always right, and the church employer is now always "possibly relevant" instead of "relevant".

With keyword search and rank fusion (#43), run on 2026-12-19 with `snowflake-arctic-embed2`: 2,647 chunks. The keyword search looks only for the legal terms of everyday words in the question ([ADR 0013](../docs/adr/0013-hybrid-search-in-postgres.md)), so most questions have no keyword ranking. All #43 numbers here were measured before two later changes: chunks with the same keyword score are ranked by meaning, and more spellings of the everyday words count, such as "Mini-Job". Compare only rows of the same run: the corpus differs between runs (2,654 chunks above, 2,647 here), and the semantic MRR is 0.24 above and 0.21 here.

| Ranking  | recall@5 | recall@10 | MRR  | Procedure in top 5 |
| -------- | -------- | --------- | ---- | ------------------ |
| Semantic | 0.44     | 0.56      | 0.21 | 1.00               |
| Keyword  | 0.04     | 0.04      | 0.02 | 0.04               |
| Combined | 0.44     | 0.60      | 0.22 | 1.00               |

The mini-job exclusion is now at rank 9: the list holds the Bill's own compound "geringfügige Beschäftigungsverhältnisse", since Postgres doesn't split German compounds. The relevance eval, three runs with Medium 3.5: Verdict accuracy 0.87 (runs 0.86, 0.86, 0.90), no hard errors, the case's passage cited in 0.29. The mini-job pensioner is now always right. A run without the compound scored 0.89; the cases that differ don't use the list, so this is the spread between runs. A first try searched all words of the question by keyword: recall@10 also reached 0.60, but common words pushed the right Bill out for two cases, and accuracy fell to 0.82 with the 3 hard errors kept.

Main and #43 on the same day, five runs each with Medium 3.5 on 2026-12-22:

|                                      | Main (#27)   | #43          |
| ------------------------------------ | ------------ | ------------ |
| Verdict accuracy (mean ± sd of runs) | 0.83 ± 0.035 | 0.88 ± 0.032 |
| Hard errors                          | 10 of 145    | 5 of 145     |
| Mini-job pensioner                   | 0/5          | 5/5          |
| Cites the case's passage             | 0.22         | 0.24         |

Only three cases differ: the mini-job pensioner, the job seeker (4/5 to 5/5) and the asylum seeker (2/5 to 3/5). The other 5 hard errors are the retail fixed-term case, "relevant" in every run on both, though mostly right in the runs before; #73 looks into it.

## Chunk report

`ChunkReport` shows how the chunker cuts every Key document in the dev database, so you can read what gets embedded. It needs the dev database from `compose.yaml` with the texts loaded by a backfill.

```sh
./gradlew :api:chunkReport
```

It writes `apps/api/build/reports/chunks/index.md`, a table of all Key documents with their chunk sizes, and one file per document with each chunk's heading path, word count and text. The heading path and the text together are what gets embedded.
