# Matching Profiles to Procedures

Decided in [ADR 0008](../adr/0008-normalized-affected-groups.md). Tables in the [data model](../data-model.md#matching-tables). This file keeps the reasoning, the attribute list and the test cases.

The matching must be:

- deterministic and cheap for the Procedure list (no LLM call per user);
- explainable: why a Procedure matches, with the cited passage;
- able to grow with more law areas and with non-boolean facts such as age or company size;
- honest about unknowns: "possibly affected" instead of a wrong yes or no.

The chat's Relevance assessment can still use the LLM for nuance on top.

## When what runs

1. **Once per Key document, without any user.** The LLM reads the law text and finds whom it addresses. Laws name their addressees themselves, for example "Arbeitgeber mit mehr als 15 Beschäftigten". The LLM expresses each addressee as Criteria, using only our Profile attributes, and describes the Effect. Our code validates the criteria, finds or creates the Affected group, and stores the Effect.
2. **Per request, without an LLM, in the backend.** The frontend sends the Profile in a `POST` body; the backend doesn't store it. The Profile is compared with every distinct Affected group. Through the Effects, each Procedure gets its best result. The list shows the Procedures that match `YES` or `POSSIBLY`, ranked by result and then Impact level.

## Model

```mermaid
flowchart LR
    subgraph browser [Browser]
        profile["Profile<br/>education = STUDENT<br/>employment = {EMPLOYEE}<br/>caring_for_relatives = true<br/>company_size = 10..49"]
    end

    subgraph legislation [legislation]
        attributes["Profile attributes<br/>name, type"]
        group["Affected group<br/>unique set of Criteria (AND)<br/>employment CONTAINS EMPLOYEE<br/>caring_for_relatives EQ true<br/>company_size GT 15"]
        effect["Effect<br/>effect, Impact level,<br/>cited passage, fully mapped"]
        procedure[Procedure]
        group -- "each Criterion checks one" --> attributes
        effect -- "affects" --> group
        procedure -- "has" --> effect
    end

    profile -. "values of" .-> attributes
    profile == "match: YES, POSSIBLY or NO" ==> group
```

- **Profile attribute**: one kind of fact, with a type. We define the list.
- **Profile**: values for some attributes. A missing value means unknown. A number can be a range, because people often only know "10 to 49 staff".
- **Criterion**: attribute, operator, value. One row of the group's link table.
- **Affected group**: a unique set of Criteria, joined by AND. Stored once, shared by Procedures.
- **Effect**: how one Procedure affects one group, with Impact level, cited passage and a verbatim quote of whom the law addresses.

## Profile attributes for v1

Values that exclude each other share one single-choice attribute (`ENUM`). Values that can combine are a multiple-choice attribute (`ENUM_SET`) or separate yes/no attributes. So the structure itself rules out impossible Profiles, without extra exclusion rules.

| Attribute              | Type       | Values                                                                                                   | Category  | Needs        |
| ---------------------- | ---------- | -------------------------------------------------------------------------------------------------------- | --------- | ------------ |
| `employment`           | `ENUM_SET` | `EMPLOYEE`, `INTERN`, `CIVIL_SERVANT`, `SELF_EMPLOYED`, `EMPLOYER`                                       | work      |              |
| `education`            | `ENUM`     | `NONE`, `PUPIL`, `APPRENTICE`, `DUAL_STUDENT`, `STUDENT`                                                 | education |              |
| `job_seeking`          | `BOOLEAN`  | arbeitslos or arbeitsuchend; can come with a mini-job                                                    | work      |              |
| `retired`              | `BOOLEAN`  | Rentner/in or Pensionär/in; can come with work                                                           | base      |              |
| `working_time`         | `ENUM`     | `FULL_TIME`, `PART_TIME`, `MINI_JOB`                                                                     | work      | `employment` |
| `fixed_term`           | `BOOLEAN`  | fixed-term contract                                                                                      | work      | `employment` |
| `parent`               | `BOOLEAN`  | has children                                                                                             | family    |              |
| `caring_for_relatives` | `BOOLEAN`  |                                                                                                          | family    |              |
| `shift_work`           | `BOOLEAN`  | shift or night work                                                                                      | work      | `employment` |
| `company_size`         | `NUMBER`   | staff count of the employer, or of one's own company for employers; the Profile holds a range, see below | work      | `employment` |
| `birth_year`           | `NUMBER`   | Exact. Matching also derives `age` from it, so criteria can say `age LT 18`.                             | base      |              |

The form groups the fields by category, and shows an attribute that needs another one only once that has a value.

Combinations: a working student is `education = STUDENT` with `employment = {EMPLOYEE}`, a pensioner with a mini-job `retired = true` with `employment = {EMPLOYEE}` and `working_time = MINI_JOB`.

Why each value exists:

| Value           | German                             | Why                                                                                                                                                |
| --------------- | ---------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| `EMPLOYEE`      | Arbeitnehmer/in                    | Core of labor law.                                                                                                                                 |
| `INTERN`        | Praktikant/in                      | Own minimum wage exceptions, for example mandatory internships.                                                                                    |
| `CIVIL_SERVANT` | Beamte/r, also judges and soldiers | Most labor law doesn't apply.                                                                                                                      |
| `SELF_EMPLOYED` | Selbstständige/r, Freelancer       |                                                                                                                                                    |
| `EMPLOYER`      | Arbeitgeber/in                     | A role, often with `SELF_EMPLOYED`.                                                                                                                |
| `PUPIL`         | Schüler/in                         | Holiday jobs. Youth labor protection and the minimum wage exception for minors depend on age.                                                      |
| `APPRENTICE`    | Auszubildende/r                    | The Vocational Training Act (BBiG) applies.                                                                                                        |
| `DUAL_STUDENT`  | Dual Studierende/r                 | Insured like apprentices. Under labor law, apprentices only in programs with vocational training; otherwise unclear. Laws address them separately. |
| `STUDENT`       | Studierende/r                      | With `EMPLOYEE`: working student, with own social insurance rules.                                                                                 |

The backend serves this list (types, values, labels) through the API. The frontend builds the Profile form from it, and the backend rejects Profiles that don't fit.

Later candidates: `state` (Bundesland) and other locations, `sector`, `hourly_wage`, `children_count`, `temporary_agency_work` (Leiharbeit), `voluntary_service` (Freiwilligendienst).

## Matching

Each Criterion gives `YES`, `NO` or `UNKNOWN`:

- `UNKNOWN` if the Profile has no value, or its range straddles the threshold (`10..49` vs `GT 15`).
- A group matches `YES` if all its Criteria are `YES`, `NO` if any is `NO`, otherwise `POSSIBLY`.
- An Effect that isn't fully mapped gives at most `POSSIBLY`.
- A Procedure takes the best result of its Effects.

Operators: `EQ`, `NEQ`, `CONTAINS`, `NOT_CONTAINS`, `GT`, `GTE`, `LT`, `LTE`. AND within a group, OR through several Effects, and negated operators cover the usual ways laws name their addressees:

- "A or B": two Effects.
- "11 to 49 staff": `company_size GT 10` and `company_size LT 50`.
- "Businesses with up to 10 staff are exempt": flip the comparison, `employment CONTAINS EMPLOYER` and `company_size GT 10`.
- "Not in the public sector": `sector NEQ PUBLIC`, once `sector` exists.
- "Under 18": `age LT 18`, derived from `birth_year` on the day of matching.

Our code stores Criteria that mean the same the same way, so they give one group: on yes/no attributes, `NEQ true` becomes `EQ false`. All numbers are whole, so `GT 10` becomes `GTE 11` and `LT 18` becomes `LTE 17`, also for `age`. This file keeps the wording of the laws.

An attribute that depends on another one needs a Criterion on that one too: `company_size GTE 50` alone would match employees for an employer's duty. If it is missing, the Effect counts as not fully mapped.

This is still to be checked by running the extraction on the 25 Labor-law procedures of term 21.

## Test cases

The last column is the best result a Profile can get, if it meets all criteria.

| Procedure                     | Whom the law addresses                                           | Criteria of the group                                                                | Best possible match                                             |
| ----------------------------- | ---------------------------------------------------------------- | ------------------------------------------------------------------------------------ | --------------------------------------------------------------- |
| Care leave reform             | employees caring for relatives, in firms with more than 15 staff | `employment CONTAINS EMPLOYEE`, `caring_for_relatives EQ true`, `company_size GT 15` | `YES`                                                           |
| Dismissal protection change   | employees in firms with more than 10 staff                       | `employment CONTAINS EMPLOYEE`, `company_size GT 10`                                 | `YES`                                                           |
| Whistleblower duty            | employers with 50 or more staff                                  | `employment CONTAINS EMPLOYER`, `company_size GTE 50`                                | `YES`                                                           |
| Minimum wage raise            | employees paid the minimum wage                                  | `employment CONTAINS EMPLOYEE`                                                       | `POSSIBLY`: not fully mapped, no wage attribute                 |
| Minimum wage raise            | employers                                                        | `employment CONTAINS EMPLOYER`                                                       | `YES`                                                           |
| Pension change (v1.5)         | people born before 1964                                          | `birth_year LT 1964`                                                                 | `YES`                                                           |
| Youth labor protection change | young people under 18                                            | `age LT 18`                                                                          | `YES`                                                           |
| Public-contract pay rules     | employers bidding for federal contracts                          | `employment CONTAINS EMPLOYER`                                                       | `POSSIBLY`: not fully mapped, no attribute for public contracts |

For the minimum wage raise, an employee gets `POSSIBLY` and a self-employed person `NO`. Its Effect "employees paid the minimum wage" and any Effect on all employees share the same group; only the Effect is marked as not fully mapped.

## Scale

Groups don't grow with combinations of traits: a group only exists because a law addresses it. They grow with the number of laws and level off, because laws keep addressing the same groups. The real growth risk is the attribute list, so the LLM may only use attributes from it.

With more levels (states, municipalities, EU) and several terms, two filters come before matching:

- **Jurisdiction**: a user only sees federal and EU law plus their own state and municipality. Needs a location in the Profile; labor law follows the workplace, tax the residence.
- **Time window**: by default only open Procedures and enacted laws still taking effect.

## Attribute changes

Groups and criteria are derived from the law text, the attribute list and the prompt.

| Change                                            | What to do                                                                                                                  |
| ------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| Add an attribute or value                         | Nothing breaks. Optionally re-extract Effects with `is_fully_mapped = false`.                                               |
| Rename an attribute                               | A migration updates one row. Criteria point to the ID.                                                                      |
| Rename a value                                    | One `UPDATE` on the criteria plus recomputing the affected `criteria_key`s, in the same migration.                          |
| Change meaning (split a value, numbers to ranges) | Re-extract the affected Key documents. The attribute hash on each Effect shows which ones were extracted with the old list. |
| Drop                                              | The database blocks dropping a used attribute. Re-extract the affected Key documents first.                                 |

A re-extraction replaces one Key document's Effects in one transaction. Groups that are no longer used are deleted. If the new result fails a check, the old one stays.

## Decisions on the Profile form

- **Company size as a simple range**, birth year exact. People rarely know their exact staff count, and a range reveals less. The form offers five ranges, following the EU size classes: 1–9, 10–49, 50–249, 250–999, 1,000+. The Profile stores a lower and upper bound, so matching works the same for any range. The ranges are part of the attribute list, so the API serves them.
- **Refine on a Procedure.** When a Procedure matches `POSSIBLY` only because the range spans the law's threshold, its detail view asks exactly that, for example "Does your employer have more than 15 staff?". The answer narrows the bound in the Profile (lower bound 16) and turns `POSSIBLY` into `YES` or `NO`. So users only give more detail where it changes an answer.

  Thresholds labor law uses, checked against the law texts on gesetze-im-internet.de on 2026-12-14:

  | Law                        | Rule                                                  | Threshold                                                            | Boundary             |
  | -------------------------- | ----------------------------------------------------- | -------------------------------------------------------------------- | -------------------- |
  | BetrVG § 1                 | works council can be elected                          | at least 5 "ständige wahlberechtigte Arbeitnehmer"                   | 4 \| 5               |
  | KSchG § 23                 | dismissal protection                                  | more than 10; apprentices don't count, part-timers count 0.5 or 0.75 | 10 \| 11             |
  | TzBfG § 8                  | right to part-time                                    | more than 15                                                         | 15 \| 16             |
  | PflegeZG § 3               | care leave                                            | more than 15 "Beschäftigte"                                          | 15 \| 16             |
  | BetrVG § 99                | works council co-decides on hiring                    | more than 20 "wahlberechtigte Arbeitnehmer"                          | 20 \| 21             |
  | SGB IX § 154               | duty to employ severely disabled people               | at least 20 jobs ("Arbeitsplätze")                                   | 19 \| 20             |
  | FPfZG § 2                  | family care leave                                     | more than 25; apprentices don't count                                | 25 \| 26             |
  | TzBfG § 9a                 | bridge part-time                                      | more than 45; may refuse more often up to 200                        | 45 \| 46, 200 \| 201 |
  | HinSchG § 12               | internal whistleblower channel                        | at least 50; some sectors regardless of size                         | 49 \| 50             |
  | BetrVG § 38                | works council members released from work              | from 200                                                             | 199 \| 200           |
  | EntgTranspG § 12           | individual right to pay information                   | more than 200                                                        | 200 \| 201           |
  | EU Recommendation 2003/361 | small and medium-sized companies                      | fewer than 50 and fewer than 250 (also fewer than 10 for micro)      | 49 \| 50, 249 \| 250 |
  | DrittelbG § 1              | one-third employee board seats                        | more than 500                                                        | 500 \| 501           |
  | EntgTranspG § 17           | requested pay equality report (a request, not a duty) | more than 500                                                        | 500 \| 501           |
  | MitbestG § 1               | equal employee board seats                            | more than 2,000                                                      | 2,000 \| 2,001       |

  The coarse ranges span most of these, so the refining question does the precise work. Limitations: laws count differently (per site or per employer, with or without apprentices, part-timers weighted, jobs instead of people), so a Profile near a threshold is uncertain anyway. Sources for the EU limits: the Commission's SME pages, not the Official Journal text itself.

- **No "indirect" Effects.** A law either affects a group or it doesn't, whatever route it takes. If an employer's new duty gives employees a new right or protection, that is an Effect on employees, with its own cited passage. Economic consequences the text doesn't state, for example higher prices or fewer hires after a minimum wage raise, are not Effects. The rule that every Effect needs a cited passage enforces this. Broader effects are an idea for a later version (see the project brief).
