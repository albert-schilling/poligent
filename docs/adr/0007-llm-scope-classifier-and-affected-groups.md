# LLM Scope classifier and Affected group extraction at ingestion time

Besides the chat, Poligent uses an LLM in two places during ingestion. Both work the same way: the LLM returns structured output, we store each result with its model and prompt version, and an eval set measures its quality.

1. **Scope classifier** (`ingestion`). The DIP-tag rule (Subject area "Arbeit und Beschäftigung" or a labor-related Central descriptor) is precise, but it misses Omnibus bills with a single labor article. Every new or changed Procedure that the rule rejects goes to the classifier. Its input is the title, the abstract, the Subject areas and the Descriptors. It returns whether the Procedure is a Labor-law procedure, with a short reason. Procedures the rule accepts never go to the LLM.
2. **Affected group extraction** (`legislation`). For each new Key document of a tracked Procedure, the LLM lists the Affected groups: which Employment statuses and Circumstances the Procedure may affect, how, and the passage that shows it. The UI filters the Procedure list by them, and the Relevance assessment in the chat builds on them.

A result is computed once and only recomputed when its input changes, or on an explicit run after a model or prompt change. That keeps costs low and results reproducible. Term 21 needs about 450 classifier calls once, then a few a day.

## Considered Options

- **Rules only.** Free and predictable, but it misses labor changes hidden in Omnibus bills.
- **LLM for every Procedure.** Costs more and is less predictable for no gain, because the rule is already precise for the Procedures it accepts.
- **Affected groups only at question time in the chat.** No stored result to filter the list by, the same work is repeated for every question, and the quality can't be measured on its own.

## Consequences

- A Labor-law procedure is no longer defined by DIP's tags alone, but also by our classifier (see the glossary).
- The UI marks Procedures that only the classifier included, so the user knows why they are listed.
- An Affected group without a cited passage is not stored. Every cited passage must exist verbatim in the Key document, and the eval checks this.
- The eval suite gets two more sets: hand-labelled Procedures for the classifier (precision and recall) and hand-labelled Affected groups for the extraction.
- Both LLM steps appear as spans in Tempo, like the chat ([ADR 0006](0006-grafana-observability-stack.md)).
