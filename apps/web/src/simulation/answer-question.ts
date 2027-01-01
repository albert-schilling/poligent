import type { ChatRequest, ChatResult, Verdict } from "#/chat/chat-answer.ts";
import type { LocalizedText, Match, ProcedureDetail } from "#/procedures/procedure.ts";
import { listProcedures } from "./procedure-matches.ts";
import type { SampleProcedure } from "./sample-procedures.ts";

/** At most this many Procedures in an answer to a broad question. */
const MAX_PROCEDURES = 3;

/** The words that lead to each sample Procedure, by its ID. */
const TOPICS: Record<string, RegExp> = {
  "working-time": /arbeitszeit|working time|stunden|hours/i,
  "minimum-wage": /mindestlohn|minimum wage/i,
  "pay-transparency": /transparen|gehalt|salary/i,
  "parental-leave": /eltern|parent/i,
  "apprentice-pay": /ausbildung|auszubildend|apprentice/i,
  "agency-work": /leiharbeit|agency/i,
  "internship-pay": /prakti|intern(ship)?\b/i,
  "care-leave": /pflege|\bcar(e|ing)\b/i,
};

/** A question about the person's situation instead of one topic. */
const BROAD_QUESTION = /vorhaben.*betreffen|bills.*affect|(meine?|my) (situation|profile?|profil)/i;

const VERDICTS: Record<Match, Verdict> = {
  YES: "RELEVANT",
  POSSIBLY: "POSSIBLY_RELEVANT",
  NO: "NOT_RELEVANT",
};

const REASONS: Record<Match, LocalizedText> = {
  YES: {
    de: "Ihre Angaben passen zu dieser Gruppe.",
    en: "Your answers match this group.",
  },
  POSSIBLY: {
    de: "Ob Sie zu dieser Gruppe gehören, lässt sich aus Ihren Angaben nicht sicher sagen.",
    en: "Your answers don't settle whether you belong to this group.",
  },
  NO: {
    de: "Ihre Angaben passen nicht zu dieser Gruppe.",
    en: "Your answers don't match this group.",
  },
};

const NOTHING_FOUND: LocalizedText = {
  de: "Keines der Beispielvorhaben passt zu dieser Frage.",
  en: "None of the sample bills matches this question.",
};

/** Answers a question from the sample Procedures, by keywords and without an LLM. */
export function answerQuestion(
  samples: readonly SampleProcedure[],
  request: ChatRequest,
): { text: string; result: ChatResult } {
  const procedures = findProcedures(listProcedures(samples, request.profile), request);
  const [mostRelevant] = procedures;

  if (!mostRelevant) {
    return { text: NOTHING_FOUND[request.language], result: { outcome: "NOTHING_FOUND" } };
  }

  return {
    text: procedures.map((procedure) => explain(procedure, request)).join("\n\n"),
    result: {
      outcome: "ASSESSED",
      verdict: VERDICTS[mostRelevant.match],
      citations: procedures.map((procedure) => ({
        ...findMainEffect(procedure).citation,
        procedureIds: [procedure.id],
      })),
      procedures: procedures.map(({ id, title }) => ({ id, title })),
    },
  };
}

/** Returns the Procedures a question is about: the given one, those of its topic, or the best Matches. */
function findProcedures(
  procedures: ProcedureDetail[],
  { question, procedureId }: ChatRequest,
): ProcedureDetail[] {
  if (procedureId !== null) return procedures.filter(({ id }) => id === procedureId);

  const onTopic = procedures.filter(({ id }) => TOPICS[id]?.test(question));
  if (onTopic.length > 0 || !BROAD_QUESTION.test(question)) return onTopic;

  return procedures.filter(({ match }) => match !== "NO").slice(0, MAX_PROCEDURES);
}

/** Returns what a Procedure changes, and whether it concerns the person. */
function explain(procedure: ProcedureDetail, { language }: ChatRequest): string {
  const { affectedGroup, description, match } = findMainEffect(procedure);

  return [
    `${procedure.title[language]} (${affectedGroup.name[language]}):`,
    description[language],
    REASONS[match][language],
  ].join(" ");
}

/** Returns the Effect that gives the Procedure its Match. */
function findMainEffect({ id, effects, match }: ProcedureDetail) {
  const effect = effects.find((candidate) => candidate.match === match);
  if (!effect) throw new Error(`${id} lacks an Effect`);

  return effect;
}
