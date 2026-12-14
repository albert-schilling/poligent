# LLM Scope classifier and Effect extraction at ingestion time

Besides the chat, Poligent uses an LLM in two places during ingestion. Both work the same way: the LLM returns structured output, we store each result with its model and prompt version, and an eval set measures its quality.

1. **Scope classifier** (`ingestion`). The Scope rule (Subject area "Arbeit und Beschäftigung" or a labor-related Central descriptor) is precise, but it misses Omnibus bills with a single labor article. Every new or changed Procedure that the rule rejects goes to the classifier. Its input is the title, the abstract, the Subject areas and the Descriptors. It returns whether the Procedure is a Labor-law procedure, with a short reason. Procedures the rule accepts never go to the LLM.
2. **Effect extraction** (`legislation`). For each new Key document of a tracked Procedure, the LLM lists the Effects: whom the Procedure addresses, as Criteria over our Profile attributes ([ADR 0008](0008-normalized-affected-groups.md)), how it affects them, with which Impact level (high, medium or low, against a fixed rubric in the prompt), and the passage that shows it. The UI filters and ranks the Procedure list by them, and the Relevance assessment in the chat builds on them.

A result is computed once and only recomputed when its input changes, or on an explicit run after a model, prompt or attribute list change. That keeps costs low and results reproducible. Term 21 needs about 450 classifier calls once, then a few a day.

## Considered Options

- **Rules only.** Free and predictable, but it misses labor changes hidden in Omnibus bills.
- **LLM for every Procedure.** Costs more and is less predictable for no gain, because the rule is already precise for the Procedures it accepts.
- **Affected groups only at question time in the chat.** No stored result to filter the list by, the same work is repeated for every question, and the quality can't be measured on its own.
- **A numeric impact score (for example 0 to 100).** Suggests a precision the LLM doesn't have, and is hard to label for the eval. Three levels with a rubric are easier to check and to explain.
- **No impact ranking.** Fine for the 25 Labor-law procedures of term 21, but the list grows with every term and with Soziale Sicherung in v1.5.

## Consequences

- A Labor-law procedure is no longer defined by DIP's tags alone, but also by our classifier (see the glossary).
- The UI marks Procedures that only the classifier included, so the user knows why they are listed.
- By default, the Procedure list shows only Procedures with a high or medium Impact level for an Effect whose Affected group matches the Profile, sorted by Impact level and then by how close the law is to taking effect. One toggle shows all.
- An Effect without a cited passage is not stored. Every cited passage must exist verbatim in the Key document, and the eval checks this.
- The eval suite gets two more sets: hand-labelled Procedures for the classifier (precision and recall) and hand-labelled Effects with their Criteria and Impact level for the extraction.
- Both LLM steps appear as spans in Tempo, like the chat ([ADR 0006](0006-grafana-observability-stack.md)).
