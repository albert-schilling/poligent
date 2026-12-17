# LLM providers for the Relevance assessment and embeddings

Checked on 2026-12-17. Prices are list prices per million tokens (MTok), without VAT.

## Summary

- **Claude** has the best documented German and native structured output in Spring AI 2.1. Inference runs "global" or "us" only. There is no EU option.
- **Mistral** is the strongest EU option: a native Spring AI starter for chat and embeddings, JSON-schema output, an EU endpoint, and low prices. Its embedding model `mistral-embed` dates from 2023.
- **Aleph Alpha** is merging into Cohere. Its new open model Bienenelfe 1.1 is reachable through a sales request or through STACKIT. The older Bienenelfe 1 is self-serve on Hetzner's Inference API (see [german-hosting.md](german-hosting.md)).
- **Apertus** (Swiss, open) is hosted by Infomaniak and Public AI through OpenAI-style APIs. It is untested for German legal text.
- **"Giotto"** is Giotto.ai, a Lausanne start-up with the models Alto and Solo and a paid API. Little is documented.
- **German hosters** (IONOS, STACKIT) serve open models, embedding models included, through OpenAI-compatible APIs in German data centers. The existing Spring AI OpenAI starter can use them by changing the base URL.

## Comparison

| Option                                      | German                                    | Structured output / tools | Spring AI 2.1                       | Price in / out per MTok              | Data location      | Self-serve for one developer    |
| ------------------------------------------- | ----------------------------------------- | ------------------------- | ----------------------------------- | ------------------------------------ | ------------------ | ------------------------------- |
| Claude Sonnet 5.5                           | 98.5 % of English (vendor)                | Native JSON schema, tools | Native starter                      | $2 / $10                             | Global or US       | Yes, $5 minimum                 |
| Claude Haiku 5.5                            | 97.4 % of English (vendor)                | Native JSON schema, tools | Native starter                      | $0.10 / $0.50                        | Global or US       | Yes                             |
| Mistral Large 4                             | "160+ languages" (vendor)                 | JSON schema, tools        | Native starter                      | $0.70 / $2.10                        | EU endpoint, +10 % | Yes                             |
| Mistral Small 4                             | as above                                  | JSON schema, tools        | Native starter                      | $0.15 / $0.60                        | EU endpoint, +10 % | Yes                             |
| Bienenelfe 1.1 (Aleph Alpha) on STACKIT     | "best in weight class" EN and DE (vendor) | Tool use (STACKIT)        | OpenAI starter, base URL            | €0.45 / €0.65                        | Germany            | Trial request, checked by hand  |
| Apertus 1.5 70B on Infomaniak               | not confirmed                             | not confirmed             | OpenAI starter, base URL            | CHF 0.70 / 2.50                      | Switzerland        | Yes, card required              |
| Apertus 1.5 70B on Public AI                | not confirmed                             | not confirmed             | OpenAI starter, base URL (untested) | $0.82 / $2.92                        | not stated         | Yes, $2 starter credit          |
| Giotto Alto                                 | not confirmed                             | not confirmed             | not confirmed                       | €2.10 / €10.50                       | "Europe"           | API key button; terms unclear   |
| IONOS (Qwen, Mistral Small, Llama, gpt-oss) | model-dependent                           | OpenAI-style              | OpenAI starter, base URL            | e.g. Mistral Small 24B $0.11 / $0.33 | Germany            | Unclear: "commercial sale only" |
| STACKIT (Qwen, Gemma, Llama, gpt-oss)       | model-dependent                           | OpenAI-style              | OpenAI starter, base URL            | e.g. Gemma 4 31B €0.45 / €0.65       | Germany (eu01)     | Trial request, checked by hand  |

"Vendor" means the vendor's own claim or benchmark. No source compares these models on German legal text. Our own Relevance eval is the only fair test.

## 1. Anthropic Claude

- **Models and prices:** Opus 5.5 $4 / $20, Sonnet 5.5 $2 / $10, Haiku 5.5 $0.10 / $0.50 for prompts up to 100k tokens ([pricing](https://platform.claude.com/docs/en/about-claude/pricing)). Batch is 50 % off. Claude 4.7 and later use a tokenizer that makes about 30 % more tokens for the same text (same page).
- **German:** Global-MMLU score relative to English: Opus 5.5 99.1 %, Sonnet 5.5 98.5 %, Haiku 5.5 97.4 % ([multilingual support](https://platform.claude.com/docs/en/build-with-claude/multilingual-support)).
- **Spring AI:** `spring-ai-starter-model-anthropic`, properties `spring.ai.anthropic.*`. It supports tool calling and native structured output through a JSON schema (`outputSchema`), for `claude-sonnet-4-6` and newer. Every object needs `"additionalProperties": false` ([Spring AI Anthropic chat](https://docs.spring.io/spring-ai/reference/2.1/api/chat/anthropic-chat.html)).
- **Data residency:** `inference_geo` is `"global"` (default) or `"us"` (1.1x price). Workspace geo, where data is stored, is `"us"` only. There is no EU option ([data residency](https://platform.claude.com/docs/en/manage-claude/data-residency)). Bedrock, Google Cloud and Foundry offer regional endpoints at a 10 % premium ([pricing](https://platform.claude.com/docs/en/about-claude/pricing)), but they need a cloud account and different Spring AI starters.
- **Sign-up:** No free tier. You buy credits, minimum $5 (pricing FAQ).
- **Embeddings:** Anthropic has no embedding model and points to Voyage AI ([embeddings](https://platform.claude.com/docs/en/build-with-claude/embeddings)). `voyage-4-large` costs $0.12 per MTok and `voyage-4` $0.06, with the first 200 M tokens free per account ([Voyage pricing](https://docs.voyageai.com/docs/pricing)). Dimensions are 256, 512, 1024 or 2048, not 1536. An EU endpoint, `eu.ai.mongodb.com`, serves all voyage-4 models ([model lifecycle](https://www.mongodb.com/docs/voyageai/models/lifecycle/)) at a 10 % premium ([geographies](https://www.mongodb.com/docs/voyageai/geographies/)). Spring AI 2.1 has no Voyage module ([embedding models](https://docs.spring.io/spring-ai/reference/2.1/api/embeddings.html)). Whether the OpenAI embedding client works against Voyage's `/v1/embeddings` is not confirmed.

## 2. Mistral (France)

- **Models and prices (USD):** Mistral Large 4 $0.70 / $2.10, Mistral Small 4 $0.15 / $0.60, Ministral 3 8B $0.15 / $0.15, `mistral-embed` $0.10, `codestral-embed` $0.15. Regional endpoints add 10 % ([pricing](https://docs.mistral.ai/inference/pricing?currency=usd)). Mistral Medium is not on the price page.
- **German:** Large 4 is "natively fluent in 160+ languages", with structured outputs, function calling and a 1M-token context ([model card](https://docs.mistral.ai/models/mistral-large-4-0)). There is no German-specific number.
- **Spring AI:** `spring-ai-starter-model-mistral-ai`. Native JSON-schema structured output for Mistral Small and later, plus tool calling ([Spring AI Mistral chat](https://docs.spring.io/spring-ai/reference/2.1/api/chat/mistralai-chat.html)). The embedding default is `mistral-embed` with 1024 dimensions ([Spring AI Mistral embeddings](https://docs.spring.io/spring-ai/reference/2.1/api/embeddings/mistralai-embeddings.html)).
- **Data residency:** EU endpoint `api.eu.mistral.ai`. "Each region is a fully independent deployment with its own capacity and data boundary". API data isn't used for training ([Mistral cloud inference](https://mistral.ai/cloud/inference/)). Where the default global endpoint processes data is not stated.
- **Sign-up:** Self-serve. A free "Experiment" plan exists ([help center](https://help.mistral.ai/en/articles/455206-how-can-i-try-the-api-for-free-with-the-experiment-plan)). Secondary sources say it needs a phone number and that free-plan requests may be used for training. Not confirmed from Mistral's own pages.
- **Embeddings:** `mistral-embed` is from 2023 (model ID `mistral-embed-23-12` on the [models page](https://docs.mistral.ai/getting-started/models/models_overview/)). Mistral's newer "Clipstral" (`mistral-multimodal-embed`) is multimodal, open-weight and has 1024 dimensions. Its API price and Spring AI support are not confirmed.

## 3. Aleph Alpha (Germany)

- Cohere and Aleph Alpha agreed to combine under the Cohere name, with Schwarz Group as backer and STACKIT as the cloud ([TechCrunch](https://techcrunch.com/2026/04/25/why-cohere-is-merging-with-aleph-alpha/), secondary). The closing status is not confirmed from a primary source.
- Current model: **Bienenelfe 1.1** (formerly Kolibri 1.1), released on 23 November 2026. It has open weights (Apache 2.0), 75B parameters with 3B active, a 1M-token context, and is built for the public sector ([release](https://aleph-alpha.com/en/news/bienenelfe-1-1-release/)).
- **API:** "Zugang zur API anfragen" means an email to sales ([sign-up page](https://aleph-alpha.com/signup-bienenelfe-api/)). There is no self-serve sign-up and no published price. The older Bienenelfe 1 (`Aleph-Alpha/Bienenelfe-1`) is self-serve on the [Hetzner Inference API](https://www.hetzner.com/ai/inference-api/) at €0.07 / €0.28, launched on 1 December 2026. Whether the old self-serve `api.aleph-alpha.com` still runs is not confirmed.
- **Practical route:** STACKIT serves it as a shared model in public preview ([STACKIT models](https://docs.stackit.cloud/products/data-and-ai/ai-model-serving/basics/available-shared-models/)) at €0.45 / €0.65 ([STACKIT pricing](https://stackit.com/en/products/data-ai/stackit-ai-model-serving)).

## 4. Swiss: Apertus

- Open model from ETH Zurich, EPFL and CSCS, 8B and 70B, Apache 2.0 ([Public AI](https://publicai.co/apertus)). No German or legal benchmark was checked. Test it before relying on it.
- **Infomaniak** (Geneva): `swiss-ai/Apertus-v1.5-70B` CHF 0.70 / 2.50. Also Mistral Small 4 CHF 0.20 / 0.75, Qwen3.8 27B CHF 0.40 / 3.00, and the embedding models Qwen3-Embedding-8B CHF 0.07 and BGE Multilingual Gemma2 CHF 0.065 ([prices](https://www.infomaniak.com/en/hosting/ai-services/prices)). It runs in Swiss data centers, is OpenAI-style, and offers 1M free credits. A payment card is required ([AI services](https://www.infomaniak.com/en/hosting/ai-services)).
- **Public AI Inference Utility:** `api.publicai.co/v1`, OpenAI-style paths, $2 starter credit ([developer platform](https://platform.publicai.co)). `GET /v1/models` lists `swiss-ai/apertus-v1.5-70b` at $0.82 / $2.92. Its data location and handling are not stated.
- **Swisscom:** Apertus for Swiss business customers only ([Swisscom](https://www.swisscom.ch/en/about/news/2025/09/02-apertus.html)). No public per-token price was found.

## 5. "Giotto"

Most likely **Giotto.ai**, a Lausanne start-up founded in 2017 ([Swissinfo](https://www.swissinfo.ch/eng/best-of-srg-content/faced-with-american-and-chinese-giants-swiss-artificial-intelligence-is-forging-its-own-path/92296467)). It offers the models Giotto Alto and Giotto Solo, and a free web app ([giotto.ai](https://giotto.ai)). The API lists Alto at €2.10 / €10.50 and Solo at €0.36 / €2.15, with an OpenAI-style example call ([API page](https://www.giotto.ai/api)). Its shared cloud processes data "in Europe". Its docs returned 403. OpenAI compatibility, structured output, tool calling and German quality are not confirmed. Third-party sources mention a flat-fee plan; not confirmed. It is not a German model.

## 6. German hosters of open models

- **IONOS AI Model Hub:** Qwen3.5 9B / 27B / 397B, Mistral Small 24B $0.11 / $0.33, gpt-oss-120b $0.17 / $0.71, Llama 3.3 70B $0.71 / $0.71. Embedding models: `bge-m3` $0.02, Qwen3-VL-Embedding-8B $0.11. It has an OpenAI-compatible API ([product page](https://cloud.ionos.com/managed/ai-model-hub)). Inference runs only in German data centers, and prompts are not logged or used for training ([data handling](https://docs.ionos.com/cloud/ai/ai-model-hub/data-handling)). The footer says "for commercial sale only". Whether an individual can sign up is not confirmed.
- **STACKIT AI Model Serving:** Gemma 4 31B, gpt-oss-120b, Llama 3.3 70B, Qwen3.8 27B and Bienenelfe 1.1 at €0.45 / €0.65. gpt-oss-20b €0.15 / €0.25. Qwen3-VL 235B €1.50 / €1.75. Embedding models: `e5-mistral-7b` €0.02 and Qwen3-VL-Embedding-8B €0.08 ([pricing](https://stackit.com/en/products/data-ai/stackit-ai-model-serving)). The base URL is `https://api.openai-compat.model-serving.eu01.onstackit.cloud/v1`. Qwen3-VL-Embedding-8B returns 4096 dimensions, and 256 to 1536 are also supported ([models](https://docs.stackit.cloud/products/data-and-ai/ai-model-serving/basics/available-shared-models/)). Region eu01 is in Germany ([regions](https://docs.stackit.cloud/platform/regions/)). The trial needs a registration that is checked by hand.
- **Spring AI:** The OpenAI starter takes `spring.ai.openai.base-url` for OpenAI-compatible servers. Whether a server enforces `json_schema` output is up to the server and must be tested ([Spring AI OpenAI chat](https://docs.spring.io/spring-ai/reference/2.1/api/chat/openai-chat.html)).

## Recommendation

**Chat:** Build the Relevance assessment on **Mistral Large 4 through the EU endpoint**, with the native Mistral starter. It keeps the Profile in the EU, supports JSON-schema output, allows self-serve sign-up, and costs about a third of Claude Sonnet. Keep **Claude Sonnet 5.5** as the benchmark in the Relevance eval. If Mistral falls clearly short on German reasoning or verbatim citations, switch to Claude and accept non-EU processing in the privacy notice. Spring AI's `ChatModel` abstraction keeps the switch to a config and starter change.

**Embeddings:** Use **Qwen3-VL-Embedding-8B on STACKIT at 1536 dimensions** through the existing OpenAI starter, with a new base URL and model name. It is hosted in Germany, costs €0.08 per MTok, and keeps the current vector size. If STACKIT's manual registration doesn't work for an individual, use `mistral-embed` (1024 dimensions, EU, native starter) and compare both in the retrieval eval.

## What would change in ADR 0011

- The title and decision: OpenAI `text-embedding-3-large` is replaced by Qwen3-VL-Embedding-8B on STACKIT (or `mistral-embed`).
- The reasoning: German hosting and no OpenAI account. The "no privacy gain" argument against open models no longer holds once the chat runs in the EU too.
- With STACKIT at 1536 dimensions, the vector column and index stay. With `mistral-embed`, the column changes to 1024 dimensions in a new migration, and `docs/data-model.md` is updated.
- Existing chunks are re-embedded. The ADR already plans for this, because each chunk stores its model.
- The consequences: `OPENAI_API_KEY` becomes `STACKIT_API_KEY` (or `MISTRAL_API_KEY`). The recorded-response test is re-recorded against the new provider.
- Considered options gain: Voyage (Anthropic's pick, but no Spring AI module and no 1536 option), IONOS `bge-m3`, and Infomaniak Qwen3-Embedding-8B.
