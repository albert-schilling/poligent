import type { Language } from "#/i18n/language.ts";
import type { Citation, ProcedureSummary } from "#/procedures/procedure.ts";
import type { Profile } from "#/profile/profile.ts";

// Written by hand until the backend has this endpoint. Then the types generated from its OpenAPI
// spec replace them (docs/conventions/api.md).

/** The body of a question to the chat. */
export type ChatRequest = {
  question: string;
  /** The language of the answer. Quotes stay in German. */
  language: Language;
  /** Limits the answer to this Procedure. Null searches all of them. */
  procedureId: string | null;
  /** A missing attribute is unknown. */
  profile: Profile;
};

/** The outcome of a Relevance assessment. */
export type Verdict = "RELEVANT" | "POSSIBLY_RELEVANT" | "NOT_RELEVANT";

/** A passage the Verdict rests on, and the Procedures its Printed paper belongs to. */
export type ChatCitation = Citation & { procedureIds: string[] };

/** What a complete answer comes to. "Nothing found" is an answer too, but not a Verdict. */
export type ChatResult =
  | {
      outcome: "ASSESSED";
      /** At most `POSSIBLY_RELEVANT` without a citation. */
      verdict: Verdict;
      citations: ChatCitation[];
      /** The Procedures the answer refers to. The Legislative state says whether the outcome is open. */
      procedures: Pick<ProcedureSummary, "id" | "title" | "legislativeState">[];
    }
  | { outcome: "NOTHING_FOUND" };

/**
 * The data of each server-sent event, by the event's name: the next piece of the text, and the
 * result at the end. An answer without the `end` event was cut off.
 */
export type ChatEvents = { text: { text: string }; end: ChatResult };
