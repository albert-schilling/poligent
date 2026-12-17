# Local embeddings with snowflake-arctic-embed2 in Ollama

Key document chunks and questions are embedded with `snowflake-arctic-embed2` (Snowflake's arctic-embed-l-v2.0), served by Ollama in the Compose stack, through Spring AI's Ollama starter. It has 1024 dimensions, takes 8192 tokens and is Apache 2.0. On German legal retrieval it beats the other open models of its size: LegalQuAD nDCG@10 is 65.5, against 50.4 for BGE-M3 ([local-embeddings.md](../research/local-embeddings.md)). Questions get the prefix `query: `, as the model expects; chunks get none. Each chunk stores the model that made its vector, so switching models means re-embedding, not migrating. This changes [ADR 0004](0004-local-first-except-llm.md): embeddings no longer leave the machine.

## Considered Options

- **OpenAI `text-embedding-3-large`, shortened to 1536 dimensions.** Strong on German and cheap at our size, but it needs an API key with credits, and the Key document text leaves the machine.
- **BGE-M3 in Ollama.** Same size and runtime, no prefix, but about 15 points behind on LegalQuAD. Our retrieval eval scored the two even: `bge-m3` found the exact passage slightly more often, `snowflake-arctic-embed2` the right Procedure slightly more often.
- **Qwen3-Embedding-4B in Ollama.** Best on every German benchmark, but seven times the parameters. In our retrieval eval it found the exact passage less often and embedded about 19 times slower than `snowflake-arctic-embed2`.
- **A hosted European model** (`mistral-embed`, or Qwen3 on STACKIT). EU-hosted, but needs an account and a key ([llm-providers.md](../research/llm-providers.md)).

## Consequences

- Compose runs an `ollama` service. The app downloads the model (about 1.2 GB) on its first start.
- Docker on a Mac can't use the GPU: the first backfill embeds about 2,400 chunks at one every 2 seconds, over an hour. An Ollama installed on the Mac does it in about 5 minutes, so `OLLAMA_BASE_URL` can point Compose to it.
- No public benchmark uses Parliament's Bill texts. The retrieval eval on our own passages confirmed the choice ([eval/README.md](../../eval/README.md#retrieval)).
- Tests use a fake embedding model. One test checks our Ollama settings against a recorded response.
- Spring AI measures every embedding call: duration (`gen_ai.client.operation`) and tokens (`gen_ai.client.token.usage`).
