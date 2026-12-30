---
marp: true
theme: default
paginate: true
title: Poligent, how retrieval improved
style: |
  section {
    font-family: Inter, "Helvetica Neue", Arial, sans-serif;
    color: #1e293b;
    padding: 60px 80px;
  }
  h1, h2 { color: #1e3a5f; }
  h2 { font-size: 44px; margin-bottom: 8px; }
  strong { color: #0f766e; }
  section:not(.lead) { justify-content: flex-start; padding-top: 70px; }
  h3 { color: #64748b; font-size: 26px; font-weight: 400; }
  section::after { color: #94a3b8; font-size: 18px; }
  table { font-size: 24px; }
---

## Retrieval improved step by step, measured each time

### 25 questions with a known passage, all labor-law Bills of the current Electoral term

| Step                                           | recall@10 | Procedure in top 5 | Verdict accuracy | Hard errors  |
| ---------------------------------------------- | --------- | ------------------ | ---------------- | ------------ |
| 1. Local embedding model, chunks by word count | 0.52      | 1.00               | 0.89             | 3 of 87      |
| 2. Chunks along headings, with heading path    | 0.56      | 1.00               | 0.83             | 10 of 145    |
| 3. Plus keyword search for legal terms         | **0.60**  | 1.00               | **0.88**         | **5 of 145** |

Keyword search for legal terms fixes the mini-job case: 0 of 5 right to 5 of 5

---

## How to read the numbers

- **recall@10:** the exact passage is among the 10 passages the LLM sees
- **Verdict accuracy, hard errors:** 29 questions, Mistral Medium 3.5
- **Hard error:** "relevant" instead of "not relevant", or the other way round
- **Runs:** step 1: 3 on 2026-12-18; steps 2 and 3: 5 each on 2026-12-22
- **Spread:** accuracy moves by about 0.03 between runs
- **Step 3:** its 5 hard errors are one retail case, also wrong in step 2 (#73)
- **Step 1 against step 2:** not comparable, the retail case only started to fail after step 1's runs. On 2026-12-18, step 2 scored 0.87 with 3 of 87 hard errors
- **Ties:** step 3 ran before keyword ties were broken by meaning

---

## What each step did

1. **Embedding model:** compared 3 local models on the same questions. `snowflake-arctic-embed2` is as good as the best and fast enough on a CPU
2. **Chunks along headings:** cut each Bill at its Artikel, § and "Zu Artikel" headings, and embed each chunk with its heading path ("Begründung › Zu Artikel 1 › Zu Nummer 3"). No passage is cut in half any more
3. **Keyword search:** "Minijob" never appears in a Bill; it says "geringfügige Beschäftigung". A short list maps everyday words to legal terms, Postgres finds them by full-text search, and both rankings are fused

---

## What did not work

- **Searching all words of the question by keyword:** common words like "Arbeitgeber" matched hundreds of chunks and pushed the right Bill out. Accuracy fell to 0.82
- **More candidates** (200 instead of 50) per ranking: no change
- **Larger models** (`qwen3-embedding:4b`): fewer exact passages, 19 times slower

### Lesson: change one thing, run the same eval, keep what the numbers support
