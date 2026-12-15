---
marp: true
theme: default
paginate: true
title: Poligent, PM meeting 1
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
  section.lead h1 { font-size: 80px; margin-bottom: 0; }
  section.lead p { font-size: 32px; }
  section::after { color: #94a3b8; font-size: 18px; }
  table { font-size: 24px; }
---

<!-- _class: lead -->
<!-- _paginate: false -->

![bg right:40% 70% Parliament dome with a magnifying glass](img/hero.svg)

# Poligent

**Could this new law affect me?**

### PM meeting 1, Dec 16

---

## Goal and user

- **Goal:** tell you if a German labor-law bill, still in parliament, may affect you, with sources
- **User:** employees in Germany; any citizen in the long run
- **Not for:** companies. They have lawyers, associations and monitoring services

<!--
Employees usually hear of a law only once it is enacted. Small employers are a possible later segment, but they need a different Profile and different answers.
-->

---

## Success metrics

| Metric                      | Target                        |
| --------------------------- | ----------------------------- |
| **Verdict accuracy** (lead) | ≥ 80 % exact match            |
| **Hard errors** (lead)      | ≤ 5 %                         |
| Grounding                   | ≥ 95 % of claims cited        |
| No false alarms             | ≥ 90 % "nothing found"        |
| Coverage                    | 100 % loaded, < 5 % `UNKNOWN` |
| Speed and cost              | < 10 s p95, < 2 cents         |

<!--
Verdict is relevant, possibly relevant or not relevant. A hard error swaps relevant and not relevant: the mistake that misleads users. All scored on a test set of 20 to 30 cases. Speed and cost are guesses until the first end-to-end run.
-->

---

## What the metrics mean

- **Verdict accuracy:** the app says relevant, possibly relevant or not relevant. How often does it match my label?
- **Hard errors:** it says relevant when the right answer is not relevant, or the other way round
- **Grounding:** each claim is backed by a quoted passage that really says so
- **No false alarms:** when nothing applies, it says "nothing found" instead of inventing a link
- **Coverage:** all labor-law bills are loaded, and almost all have a known stage in parliament
- **Speed and cost:** 95 % of answers in under 10 s, each under 2 cents of LLM cost

<!--
Example of a test case: Profile "part-time employee, 15 hours a week", question "Does the minimum wage bill affect me?", expected Verdict "relevant", with the passage that shows it.
Exact match: "possibly relevant" against an expected "relevant" counts as wrong, so hedging doesn't score.
Hard errors are the dangerous mistakes: telling someone a law doesn't concern them when it does, or the reverse.
Grounding is checked by a second LLM call as judge, and spot-checked by hand.
UNKNOWN means the Bundestag's free-text status didn't map to one of our Legislative states.
-->

---

## Week 12: foundation, then one answer end to end

1. ✅ Goal, user and metrics
2. Skeleton: backend, frontend, Postgres in Docker, CI
3. Tracing in Grafana
4. Labor-law bills loaded from the Bundestag
5. Bill texts chunked and embedded
6. Test set drafted
7. **First end-to-end run:** question + Profile → cited answer

<!--
Repo, CI and design docs (brief, glossary, eight ADRs, data model) already exist. Tracked as epic 6 with sub-issues 7 to 13 on GitHub. Week 13: daily sync, Scope classifier, Effect extraction and matching. Midterm on Jan 8: live demo and first test scores.
-->

---

## Risks and asks

- **Risk:** only 3.5 days before the break. Cut: tracing only traces, end to end only via curl
- **Risk:** test labels are my own judgement, not a lawyer's
- **Ask:** are these metrics and targets right for the capstone?
- **Ask:** is the week 12 scope realistic, or cut more?

---

<!-- _class: lead -->
<!-- _paginate: false -->

# Thank you

### Questions and feedback welcome
