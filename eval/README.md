# Eval

Test sets to score Poligent against. The success metrics they feed are in [PROJECT_BRIEF.md](../PROJECT_BRIEF.md#success-metrics).

## Relevance assessment

[relevance/cases.yaml](relevance/cases.yaml) holds 29 cases for the chat's Relevance assessment, scored as Verdict accuracy and hard errors.

Status: draft. The expected answers still need a review by hand.

### Format

Each case has:

- `profile`: values for some [Profile attributes](../docs/research/profile-matching.md#profile-attributes-for-v1). A missing attribute means unknown.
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
