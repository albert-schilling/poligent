# Eval

Test sets to score Poligent against. The success metrics they feed are in [PROJECT_BRIEF.md](../PROJECT_BRIEF.md#success-metrics).

## Relevance assessment

[relevance/cases.yaml](relevance/cases.yaml) holds 29 cases for the chat's Relevance assessment, scored as Verdict accuracy and hard errors.

Status: draft. The expected answers still need a review by hand.

### Format

Each case has:

- `profile`: values for some [Profile attributes](../docs/research/profile-matching.md#profile-attributes-for-v1). A missing attribute means unknown.
- `question`: what the user asks, in German or English.
- `procedure`: the Procedure the case is about, by its DIP ID.
- `expected`: the expected answer:
  - `RELEVANT`: the bill addresses someone with this Profile and question.
  - `NOT_RELEVANT`: the bill is about another group, or explicitly excludes this one.
  - `POSSIBLY_RELEVANT`: it depends on a fact that neither the Profile nor the question settles, for example whether the employer works on federal contracts.
  - `NOTHING_FOUND`: no labor-law Procedure covers the question. This is the "nothing found" answer, not a Verdict, and the case has no `procedure`.
- `passage`: the sentence in the Bill that supports the expected Verdict, with the Bill's Printed paper number. It is verbatim. Checks ignore line breaks and hyphens at line ends, which the PDF adds.

The Verdict is about whether the bill would affect the person, not whether it will pass. It counts only effects in the person's current or next life stage, not ones decades away. Otherwise every pension law would be relevant to everyone. A 30-year-old employee is not affected by a tax break for people working past the retirement age.

### How the cases were chosen

- **Procedures**: 12 of the 22 labor-law Procedures of term 21, as loaded on 2026-12-16. They cover enacted, passed, in-deliberation and introduced bills, government and opposition bills and a Federal Council bill, and different groups: pensioners, parents, researchers, students, job seekers and pupils.
- **Per Procedure**: one Profile the bill addresses. Where possible, one Profile it excludes, based on the bill's own text, such as mini-jobs, civil servants or the self-employed in the Aktivrente. And one where a missing fact makes it only possibly relevant. The excluded Profiles are the hard cases: answering "relevant" there is a hard error.
- **Nothing found**: labor topics people ask about that no Procedure of term 21 covers, checked against the titles and abstracts of all 22. A new bill can change that, so these cases are dated by the load above.
- **Language**: mostly German, as most users will ask, and a few English questions to check that answers follow the user's language.
