---
marp: true
theme: default
paginate: true
title: Poligent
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
  section img { display: block; margin: 70px auto 0; }
  h3 { color: #64748b; font-size: 26px; font-weight: 400; }
  section.lead h1 { font-size: 80px; margin-bottom: 0; }
  section.lead p { font-size: 32px; }
  section::after { color: #94a3b8; font-size: 18px; }
---

<!-- _class: lead -->
<!-- _paginate: false -->

![bg right:40% 70% Parliament dome with a magnifying glass](img/hero.svg)

# Poligent

**Could this new law affect me?**

### German labor-law bills, matched to you,<br>before they become law

<!--
Poligent is a portfolio project in AI engineering: RAG, agentic workflows, evals and observability on one narrow, real problem.
-->

---

## Today you learn about new laws too late

![w:1050 Bill timeline: Poligent covers every stage, existing tools only the final law](img/timeline.svg)

<!--
gesetze-im-internet.de and buzer.de search enacted law. Every federal bill is published through the DIP API, but the raw data is hard to read. Poligent covers the time when a bill can still change, and when knowing about it helps most.
-->

---

## One Profile, a Match for every bill

![w:1050 Profile plus bill gives affects you, possibly or does not affect you](img/idea.svg)

<!--
The Profile stays in the browser. Once per bill, an LLM extracts whom it affects and how. Matching your Profile against that runs in code: yes, possibly or no. In the chat, an LLM gives a Verdict with its reasoning and the passages it cites from the official documents. There is no numeric confidence score.
-->

---

## Four steps from parliamentary data to an answer

![w:1100 Pipeline: ingest, retrieve, match, assess](img/pipeline.svg)

<!--
1. Ingest: daily incremental sync of the DIP API, the Scope rule and an LLM Scope classifier for edge cases. The free-text DIP status becomes one of a few Legislative states. Key documents are chunked and embedded.
2. Retrieve: structured and semantic search over one Postgres and pgvector store.
3. Match: once per bill, an LLM extracts the Effects with cited passages. Profiles are matched against them in code, without an LLM.
4. Assess: in the chat, an LLM Verdict grounded only in retrieved text.
-->

---

## Every answer shows how open the outcome is

![w:1100 Legislative states from introduced to enacted, warning gets weaker](img/states.svg)

<!--
The earlier the state, the stronger the warning. UNKNOWN carries the strongest warning. MERGED and FAILED cover bills that moved or ended. Quotes stay in German, and nothing is legal advice.
-->

---

## A modular monolith that runs on one laptop

![w:1050 Web app, backend and Postgres in Docker, calling the DIP API and an LLM provider](img/architecture.svg)

<!--
Spring Modulith keeps three modules: ingestion, legislation and assessment. By default, each module owns its tables. The only external calls go to the DIP API and the LLM provider. Every LLM call records duration and tokens, so cost and latency show up in Grafana.
-->

---

## Quality is measured, not assumed

![w:1100 Four evals: retrieval, scope classifier, effects, verdicts](img/evals.svg)

<!--
The eval set is built before the retrieval code and runs with nx eval. Each run writes a report and sends its scores to Grafana.
-->

---

## Design is done, code comes next

![w:1100 Roadmap: design done, data rules in progress, skeleton and first answers next](img/roadmap.svg)

<!--
Done: project brief, glossary, eight ADRs and the data model. Next: the Scope rule and state mapping, then the Nx monorepo and Docker stack, then the eval set and DIP client.
-->

---

<!-- _class: lead -->
<!-- _paginate: false -->

![bg right:40% 70% Parliament dome with a magnifying glass](img/hero.svg)

# Thank you

**Poligent**

### Questions and feedback welcome
