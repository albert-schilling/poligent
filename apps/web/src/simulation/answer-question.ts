import type { ChatRequest, ChatResult, Verdict } from "#/chat/chat-answer.ts";
import type {
  LegislativeState,
  LocalizedText,
  Match,
  ProcedureDetail,
} from "#/procedures/procedure.ts";
import { bestMatch } from "./matching.ts";
import { matchProcedure } from "./procedure-matches.ts";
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

/** The Legislative states whose outcome is settled. */
const SETTLED_STATES: readonly LegislativeState[] = ["ENACTED", "MERGED", "FAILED"];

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

const OPEN_NOTE: LocalizedText = {
  de: "Das Vorhaben ist noch nicht abgeschlossen, der Ausgang ist offen.",
  en: "The bill is still in progress and its outcome is open.",
};

const SETTLED_NOTE: LocalizedText = {
  de: "Das Verfahren ist abgeschlossen.",
  en: "The procedure is over.",
};

const UNKNOWN_NOTE: LocalizedText = {
  de: "Der Stand des Verfahrens ist unklar. Verlassen Sie sich nicht auf diese Einordnung.",
  en: "Where the procedure stands is unclear. Do not rely on this assessment.",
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
  const procedures = findProcedures(
    samples.map((sample) => matchProcedure(sample, request.profile)),
    request,
  );

  if (procedures.length === 0) {
    return { text: NOTHING_FOUND[request.language], result: { outcome: "NOTHING_FOUND" } };
  }

  return {
    text: procedures.map((procedure) => explain(procedure, request)).join("\n\n"),
    result: {
      outcome: "ASSESSED",
      verdict: VERDICTS[bestMatch(procedures.map(({ match }) => match))],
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

  return procedures
    .filter(
      ({ legislativeState, match }) => !SETTLED_STATES.includes(legislativeState) && match !== "NO",
    )
    .slice(0, MAX_PROCEDURES);
}

/** Returns what a Procedure changes, why it concerns the person or not, and how open its outcome is. */
function explain(procedure: ProcedureDetail, { language }: ChatRequest): string {
  const { affectedGroup, description, match } = findMainEffect(procedure);

  return [
    `${procedure.title[language]} (${affectedGroup.name[language]}):`,
    description[language],
    REASONS[match][language],
    findStateNote(procedure.legislativeState)[language],
  ].join(" ");
}

/** Returns the Effect that gives the Procedure its Match. */
function findMainEffect({ id, effects, match }: ProcedureDetail) {
  const effect = effects.find((candidate) => candidate.match === match);
  if (!effect) throw new Error(`${id} lacks an Effect`);

  return effect;
}

function findStateNote(state: LegislativeState): LocalizedText {
  if (state === "UNKNOWN") return UNKNOWN_NOTE;

  return SETTLED_STATES.includes(state) ? SETTLED_NOTE : OPEN_NOTE;
}
