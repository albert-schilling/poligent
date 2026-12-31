# Chat with Mistral Medium 3.5 on Mistral's EU endpoint

The Relevance assessment calls Mistral Medium 3.5 (`mistral-medium-2604`) on `api.eu.mistral.ai`, through Spring AI's Mistral starter. Mistral answers in the JSON schema of our answer type, so we parse no free text. The EU endpoint is its own deployment with its own data boundary, so the Profile and the question stay in the EU ([llm-providers.md](../research/llm-providers.md)). Temperature is 0, so the same question and Profile get the same Verdict as far as the model allows.

## Considered Options

- **Mistral Large 4.** Mistral's strongest model, but it always reasons before it answers. On one question with 10 passages, it thought for about 3,100 tokens and took 31 s, against 2.4 s for Medium 3.5. The brief targets under 10 s per answer. Mistral accepts a lower effort (`low` took 15 s), but Spring AI can only ask for high or none, as of this decision. In the relevance eval, both got 90 % of the Verdicts right with no hard errors, but Large 4 took 29 s per answer at the median, against 3.5 s ([eval/README.md](../../eval/README.md#results)).
- **Mistral Small 4.** Faster (1.6 s) and cheaper, but weaker. Worth a run in the relevance eval if cost matters.
- **Claude.** Best documented German, but no EU processing: inference runs global or in the US.
- **German hosters (STACKIT, IONOS) with open models.** Data stays in Germany, but sign-up is a manual trial request, and the models are untested on our cases.

## Consequences

- The app needs `MISTRAL_API_KEY`. Compose refuses to start without it. CI and tests set a dummy key, and tests answer Mistral's calls with WireMock.
- Mistral Medium is not on Mistral's price page, so the cost per answer has to be read from the token counts Spring AI records.
- Mistral retires Medium 3.5 on 2027-04-30 and names Large 4 as its replacement, so the chat needs a new model before then. The Effect extraction already runs on Large 4 ([ADR 0014](0014-effect-extraction-in-parts-with-mistral-large.md)).
- A model change is one line in `application.yaml`, checked by the relevance eval.
