# Local embedding models for German legal text

Checked on 2026-12-17. The question: which open embedding model retrieves German labor-law bills best when it runs on CPU in Docker Compose on a Mac? Docker on a Mac has no GPU access.

## Summary

- No public benchmark uses Bundestag bills. The closest are **LegalQuAD** (German legal QA), **GerDaLIR** (German legal retrieval), **GermanQuAD** and **MIRACL-de**. Our own eval is the real test.
- **snowflake-arctic-embed-l-v2.0** is a drop-in alternative to BGE-M3. It has the same size and architecture, is built on BGE-M3's base model, and scores clearly higher on German legal retrieval: LegalQuAD 65.5 vs 50.4. It is an official Ollama model (`snowflake-arctic-embed2`).
- **Qwen3-Embedding-4B** scores best on every German task but has 4B parameters. It is feasible on CPU for our small corpus, but slow.
- **BGE-M3** is solid and needs no prefixes, but it is behind arctic-embed-l-v2.0 on the German tasks where both have results.

## German retrieval scores (nDCG@10, MTEB results repository)

All scores come from the result JSON files in [embeddings-benchmark/results](https://github.com/embeddings-benchmark/results/tree/main/results), one folder per model. "–" means no result is published.

| Model                                  | Params             | LegalQuAD | GerDaLIRSmall | GermanQuAD | MIRACL-de (hard neg.) | XMarket-de |
| -------------------------------------- | ------------------ | --------- | ------------- | ---------- | --------------------- | ---------- |
| Qwen3-Embedding-4B                     | 4.0B               | **66.6**  | **44.6**      | 95.3       | **63.0**              | **31.7**   |
| snowflake-arctic-embed-l-v2.0          | 568M               | 65.5      | 42.7          | 94.2       | 59.0                  | 27.0       |
| jina-embeddings-v5-text-small          | 677M               | 63.6      | 40.7          | **95.5**   | 58.0                  | 28.9       |
| EmbeddingGemma-300M                    | 308M               | 60.4      | 34.3          | –          | 56.6                  | –          |
| jina-embeddings-v3                     | 572M               | 59.4      | 36.7          | 94.2       | 53.7                  | 28.3       |
| Qwen3-Embedding-0.6B                   | 0.6B               | 52.5      | 36.4          | 92.0       | 54.2                  | 21.5       |
| nomic-embed-text-v2-moe                | 475M (305M active) | 51.7      | –             | –          | 58.2                  | –          |
| multilingual-e5-large-instruct         | 560M               | 51.3      | 21.3          | 93.2       | 43.4                  | 24.4       |
| BGE-M3                                 | 568M               | 50.4      | –             | –          | 57.6                  | –          |
| granite-embedding-311m-multilingual-r2 | 311M               | 37.9      | –             | –          | 51.0                  | –          |
| EmbeddingGemma 2                       | 740M (270M text)   | –         | –             | –          | 55.2                  | –          |

The MIRACL-de numbers match the [wz-it.com blog](https://wz-it.com/en/blog/best-embedding-models-german/). The legal-task numbers are not in the blog. They were read from the result files directly.

## Candidates

- **BGE-M3:** 1024 dims, 8192 tokens, MIT. No query instruction needed ([model card](https://huggingface.co/BAAI/bge-m3)). Ollama `bge-m3`, 567M, 1.2 GB ([Ollama](https://ollama.com/library/bge-m3)). TEI supports XLM-RoBERTa ([TEI models](https://huggingface.co/docs/text-embeddings-inference/supported_models)).
- **snowflake-arctic-embed-l-v2.0:** 568M parameters, 303M of them non-embedding. Built on `BAAI/bge-m3-retromae`, 8192 tokens, Apache 2.0, commercial use free. 1024 dims, with MRL down to 256 dims at under 3 % loss. Queries need the prefix `query: `, documents need none ([model card](https://huggingface.co/Snowflake/snowflake-arctic-embed-l-v2.0), [paper](https://arxiv.org/abs/2412.04506)). Ollama `snowflake-arctic-embed2`, 1.2 GB, 8K context ([Ollama](https://ollama.com/library/snowflake-arctic-embed2)). Listed by TEI.
- **Qwen3-Embedding-0.6B / 4B:** Apache 2.0, 32K context, MRL from 32 dims up to 1024 (0.6B) or 2560 (4B). Queries need `Instruct: {task}\nQuery:{query}`. Documents need none ([0.6B card](https://huggingface.co/Qwen/Qwen3-Embedding-0.6B)). Ollama `qwen3-embedding:0.6b` is 639 MB and `:4b` is 2.5 GB ([Ollama](https://ollama.com/library/qwen3-embedding)). The 4B model's 2560 dims exceed pgvector's 2000-dim index limit for `vector`, so we'd request 1024 or 1536.
- **EmbeddingGemma-300M:** 768 dims, MRL 512/256/128, only 2048 tokens. Gemma license, gated download. Prompts: `task: search result | query: …` and `title: none | text: …`. No float16 ([model card](https://huggingface.co/google/embeddinggemma-300m)). Ollama `embeddinggemma`, 622 MB ([Ollama](https://ollama.com/library/embeddinggemma)).
- **EmbeddingGemma 2** (October 2026): Apache 2.0, 8192 tokens, 768 dims, same prompts ([model card](https://huggingface.co/google/embeddinggemma-2)). Its German MIRACL score is lower than v1's. No Ollama model found.
- **multilingual-e5-large(-instruct):** MIT, but only 512 tokens. The instruct version needs `Instruct: …\nQuery: …` ([model card](https://huggingface.co/intfloat/multilingual-e5-large-instruct)). It is weak on GerDaLIR.
- **jina-embeddings-v3 / v5-text-small:** strong scores, but **CC BY-NC 4.0**. Commercial use requires contacting Jina ([v3](https://huggingface.co/jinaai/jina-embeddings-v3), [v5-small](https://huggingface.co/jinaai/jina-embeddings-v5-text-small)). Not an option for us.
- **granite-embedding-311m-multilingual-r2** (April 2026): Apache 2.0, 768 dims, 32K tokens, German among its enhanced languages ([model card](https://huggingface.co/ibm-granite/granite-embedding-311m-multilingual-r2)). Weak on LegalQuAD. Ollama only has the older 278M version ([Ollama](https://ollama.com/library/granite-embedding)).
- **nomic-embed-text-v2-moe:** Apache 2.0, 768 dims (MRL to 256), only 512 tokens, prefixes `search_query: ` and `search_document: ` ([model card](https://huggingface.co/nomic-ai/nomic-embed-text-v2-moe)).

Our chunks are about 300 words, roughly 400 to 500 German tokens. That is close to the 512-token limit of e5 and nomic, so both are risky.

## Runtime and Spring AI 2.1

- **Ollama + `spring-ai-starter-model-ollama`:** native starter, `spring.ai.ollama.base-url` and `spring.ai.ollama.embedding.model`. Spring AI can pull the model on start with `spring.ai.ollama.init.pull-model-strategy: when_missing`, though the docs advise against this in production ([Spring AI Ollama embeddings](https://docs.spring.io/spring-ai/reference/api/embeddings/ollama-embeddings.html)). The `ollama/ollama` image itself does not pull on start. Models live in the `/root/.ollama` volume ([Ollama Docker](https://docs.ollama.com/docker)). Ollama's `/api/embed` takes `dimensions` ([API](https://github.com/ollama/ollama/blob/main/docs/api.md)), and `OllamaEmbeddingOptions` in v2.1.0 has a `dimensions` field ([source](https://github.com/spring-projects/spring-ai/blob/v2.1.0/models/spring-ai-ollama/src/main/java/org/springframework/ai/ollama/api/OllamaEmbeddingOptions.java)). The docs page doesn't list it.
- **TEI + OpenAI starter:** TEI has an arm64 CPU image (`cpu-arm64-1.10`), downloads `--model-id` on start, and serves `/v1/embeddings` ([quick tour](https://huggingface.co/docs/text-embeddings-inference/quick_tour), [supported models](https://huggingface.co/docs/text-embeddings-inference/supported_models)). It would keep the current OpenAI starter with a new `base-url`. It also serves XLM-RoBERTa rerankers.
- **Fit:** Ollama fits better. It has a native starter and an official image, and it can pull the model at startup through Spring AI. TEI is the fallback if Ollama misbehaves.
- **Prefixes:** Spring AI adds no query prefixes. For arctic-embed (`query: `) or Qwen3 (instruction), the app must prepend the prefix to the user's question before embedding it. Chunks are embedded as they are.

## Reranker

`bge-reranker-v2-m3` runs on TEI as an XLM-RoBERTa reranker ([TEI models](https://huggingface.co/docs/text-embeddings-inference/supported_models)). Ollama's API docs list no rerank endpoint ([API](https://github.com/ollama/ollama/blob/main/docs/api.md)). With a few thousand chunks, first measure how often the right chunk is in the top 10. Add a reranker only if it is there but not at the top.

## Recommendation

Use **snowflake-arctic-embed-l-v2.0 via Ollama (`snowflake-arctic-embed2`) at 1024 dims**, with `spring-ai-starter-model-ollama`. It is the same size and runtime as BGE-M3, needs only a `query: ` prefix, and leads BGE-M3 by 15 points on German legal QA (LegalQuAD). The migration changes the vector column to `vector(1024)`.

Confirm it in the eval before settling. Embed all chunks of the documents in `eval/relevance/cases.yaml`, then use each case's `question` as the query, and use the chunk containing its `passage.text` as the target. Compare `snowflake-arctic-embed2`, `bge-m3` and `qwen3-embedding:4b` (at 1024 dims) on:

- recall@5 and recall@10 and MRR over the 25 cases
- the time to embed the whole corpus on CPU, the query latency, and the container's RAM

Switch to Qwen3-4B only if it clearly wins on recall and its latency is acceptable.

## Not verified

- No CPU speed figures from a primary source. Granite's 1828 docs/s is on an H100.
- Ollama's quantization for `bge-m3` and `snowflake-arctic-embed2`. The 1.2 GB size suggests F16.
- BGE-M3 has no published GerDaLIR or GermanQuAD results, and EmbeddingGemma 2 has no legal-task results.
- The MTEB leaderboard UI was not checked, only the raw result files. Scores may come from different MTEB versions.
- Whether Spring AI 2.1 sends `dimensions` to Ollama end to end.
