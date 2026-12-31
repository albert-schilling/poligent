# Effect extraction in parts, with Mistral Large 4

The Effect extraction ([ADR 0007](0007-llm-scope-classifier-and-affected-groups.md)) reads each Key document in parts and asks Mistral Large 4 (`mistral-large-4-0`) once per part, on the same EU endpoint as the chat ([ADR 0012](0012-mistral-chat-in-the-eu.md)). The sources are in the research comment on [#39](https://github.com/albert-schilling/poligent/issues/39).

- **Model.** Large 4 always reasons, which was too slow for the chat, but nobody waits for the extraction. It costs less per token than Medium 3.5, which Mistral retires on 2027-04-30.
- **Parts.** Some Key documents have over 100,000 tokens. On long documents, models mostly leave out whole entries, so we would miss Affected groups. A part ends at a heading, or between sentences if a section is too long. It holds up to 3,000 words, a guess the eval (#84) has to check.
- **Quotes.** The LLM names sentences by number and our code copies them, as in the chat. So every quote is verbatim, but it can still fail to support the Effect. The eval checks that too.
- **Duplicates.** A Bill says the same thing in its summary, its law text and its explanation. Our code merges Effects of different parts on the same Affected group, equally mapped, that change the same section of a law, and keeps the one with the highest Impact level. Without a section, only Effects that read the same are merged. Effects of one part are never merged: the LLM lists each change once per part, so they are different changes. If two parts list several changes to one section, they are paired by Impact level.
- **All or nothing.** If one part fails or its answer is cut off, nothing of the document is stored, and the next run tries it again.

## Considered Options

- **Medium 3.5, as in the chat.** One model for both, but it retires soon and costs more.
- **One call per document.** No duplicates and no lost cross-references, but probably more missed Effects. Nobody has measured it for German Bills or Mistral, so the eval compares both.
- **Showing the LLM what earlier parts found.** Fewer duplicates, but one wrong Effect could spread to later parts, and the result depends on the LLM instead of a rule.
- **Merging all Effects on the same group.** No duplicates, but an Omnibus bill can change several things for employees, and only one would be left.

## Consequences

- The extraction has its own Mistral client, with a longer timeout, few retries (also on 429) and a token limit. It is set under `legislation.effect-extraction` in `application.yaml`.
- Duplicates stay when the LLM names no section, or names it differently. They don't change which Procedures match, because a Procedure takes the best result of its Effects.
- Spring AI can only ask Large 4 for `high` or no reasoning effort. We leave it to the model's default.
- Spring AI drops Mistral's counts of cached and reasoning tokens, so those aren't recorded.
- An Effect on a group that no attribute fits is left out by the LLM itself, as the prompt asks, so we can't count these. The eval has to find them.
- If the LLM's words for the addressee aren't verbatim in the sentence it names, the whole sentence is stored as the quote. It is still verbatim, but longer than needed.
- The counter `legislation.effects.stored` counts each Effect stored from an extraction once, however many Procedures cite the document. Its tag `fully_mapped` shows how many aren't fully mapped ([ADR 0008](0008-normalized-affected-groups.md)).
- `--backfill` runs the extraction after loading. The evals load without it, so they stay fast and cheap.
