# Affected groups as shared, normalized sets of criteria

To show a user the Procedures that may affect them, without an LLM call per request, we store whom each Procedure addresses in a form that can be matched against a Profile in code.

- **Profile attributes** are a fixed list we define: `employment`, `education`, `company_size` and so on, each with a type. They live in Kotlin and in a `profile_attributes` table filled by a migration, checked against each other at startup. Values that exclude each other share one single-choice attribute; values that combine are a multiple-choice attribute or separate yes/no attributes. So no extra exclusion rules are needed.
- A **Criterion** is one condition on one attribute, for example `company_size GTE 50` or `sector NEQ PUBLIC`. Negated operators cover exemptions; a NOT or OR over whole groups isn't needed.
- An **Affected group** is a unique set of Criteria, joined by AND, for example "employers with 50 or more staff". It is stored once, and every Procedure that addresses it points to it.
- An **Effect** links one Procedure to one Affected group: how it affects them, the Impact level, the cited passage and a quote of whom the law addresses. There are no "indirect" Effects: if an employer's new duty gives employees a new right, that is an Effect on employees with its own passage. Economic consequences the text doesn't state are not Effects.

The LLM extraction ([ADR 0007](0007-llm-scope-classifier-and-affected-groups.md)) may only use attributes from the list. Our code validates its criteria, finds or creates the group, and stores the Effect with the model, the prompt version and a hash of the attribute list. If the law addresses a narrower group than the attributes can express, the Effect is marked as not fully mapped.

Matching gives each Criterion `YES`, `NO` or `UNKNOWN` (no value, or a range across the threshold). A group matches `YES` if all are `YES`, `NO` if any is `NO`, otherwise `POSSIBLY`. A not fully mapped Effect gives at most `POSSIBLY`. A Procedure takes the best result of its Effects.

Matching runs in the backend, in memory. The frontend sends the Profile in the body of a `POST` request, never in the URL, and the backend doesn't store it. The backend serves the attribute list, and the frontend builds the Profile form from it.

Details and test cases: [docs/research/profile-matching.md](../research/profile-matching.md).

## Considered Options

- **Tags.** Profiles and Procedures link to yes/no conditions, and match if they share one. Simplest, but it can't express AND or thresholds: "employers with 50 or more staff" becomes "employers".
- **A separate `criteria` table** that stores each distinct criterion once. With attributes in a table, it adds a middle entity that only saves bytes.
- **Matching in the frontend.** The Profile would never leave the browser for the list, but the browser would have to load every group.
- **Criteria as JSONB on each group.** One table, simpler to read and write. Rejected because the database can't check the criteria, renames touch every group, and matching stored Profiles in SQL later is clumsier.
- **One group per Procedure, not shared.** Simpler writes, but the same group is stored many times, and "which laws address employers with 50 or more staff?" needs a comparison of criteria sets.
- **Rule expressions** (full AND, OR, NOT trees, for example JSON Logic). Fully expressive, but harder for the LLM to produce and for us to test and explain. Several Effects on one Procedure already give OR.
- **LLM per request.** Handles anything, but costs money per request and isn't deterministic. Already rejected for the list in ADR 0007.

## Consequences

- Four tables instead of one: `profile_attributes`, `affected_groups`, `affected_group_criteria`, `procedure_effects`.
- `affected_groups.criteria_key` (the sorted criteria as text) enforces that each set exists once, which a link table alone can't.
- Groups are derived data. Adding an attribute or renaming one is a migration. Changing the meaning of an attribute or dropping it means extracting the affected Key documents again. The attribute hash on each Effect tells an attribute change from a prompt change.
- The Profile holds company size as a simple range (five EU size classes), and birth year exactly. When a range spans a law's threshold, the Procedure's detail view asks the exact question and narrows the range.
- Not fully mapped Effects show which attribute is worth adding next. We count them as a metric.
- If Profiles are stored later, for example for notifications, finding all Profiles a new law affects becomes a join in SQL.
