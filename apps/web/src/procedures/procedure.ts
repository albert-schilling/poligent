import type { Language } from "#/i18n/language.ts";
import type { Education, Employment, Profile } from "#/profile/profile.ts";

// Written by hand until the backend has these endpoints. Then the types generated from its OpenAPI
// spec replace them (docs/conventions/api.md).

/** A text in every language of the UI. */
export type LocalizedText = Record<Language, string>;

/** Our classification of where a Procedure stands. */
export type LegislativeState =
  | "INTRODUCED"
  | "IN_DELIBERATION"
  | "DECISION_READY"
  | "PASSED"
  | "ENACTED"
  | "MERGED"
  | "FAILED"
  | "UNKNOWN";

/** How strongly a Procedure would change things for an Affected group. */
export type ImpactLevel = "HIGH" | "MEDIUM" | "LOW";

/** Whether an Affected group, an Effect or a Procedure applies to the Profile. */
export type Match = "YES" | "POSSIBLY" | "NO";

/** The body a Procedure step belongs to. */
export type Chamber = "PARLIAMENT" | "FEDERAL_COUNCIL";

/** One step in a Procedure's history. */
export type ProcedureStep = {
  id: string;
  title: LocalizedText;
  /** Null for the promulgation, which belongs to no Chamber. */
  chamber: Chamber | null;
  occurredOn: string;
};

/** One condition on one Profile attribute. */
export type Criterion =
  | { attribute: "employment"; operator: "CONTAINS" | "NOT_CONTAINS"; value: Employment }
  | { attribute: "education"; operator: "EQ" | "NEQ"; value: Education }
  | {
      attribute: "companySize";
      operator: "EQ" | "NEQ" | "GT" | "GTE" | "LT" | "LTE";
      value: number;
    }
  | {
      attribute: "publicSector" | "jobSeeking" | "retired" | "caringForRelatives";
      operator: "EQ" | "NEQ";
      value: boolean;
    };

/** Whether the Profile meets a Criterion. `UNKNOWN` if it lacks the value or its range spans the limit. */
export type CriterionResult = "YES" | "NO" | "UNKNOWN";

/** Word-for-word sentences of a Printed paper, in German. */
export type Citation = { quote: string; documentNumber: string; pdfUrl: string | null };

/** How a Procedure affects one Affected group, and whether the Profile belongs to it. */
export type Effect = {
  affectedGroup: {
    name: LocalizedText;
    /** All must hold. The results explain the Match. */
    criteria: (Criterion & { result: CriterionResult })[];
  };
  description: LocalizedText;
  impactLevel: ImpactLevel;
  /** False if the law addresses a narrower group than the Criteria can say. */
  isFullyMapped: boolean;
  match: Match;
  citation: Citation;
};

/** A Procedure as the list shows it. */
export type ProcedureSummary = {
  id: string;
  title: LocalizedText;
  summary: LocalizedText;
  legislativeState: LegislativeState;
  /** The best Match of its Effects. */
  match: Match;
  /** The highest Impact level of the Effects with that Match. */
  impactLevel: ImpactLevel;
  latestStep: ProcedureStep;
  updatedOn: string;
};

/** An official document that belongs to a Procedure. */
export type PrintedPaper = {
  documentType:
    | "BILL"
    | "COMMITTEE_RECOMMENDATION"
    | "AMENDMENT"
    | "STATEMENT"
    | "DECISION"
    | "OTHER";
  chamber: Chamber;
  documentNumber: string;
  pdfUrl: string | null;
};

/** A Procedure with everything its detail view shows. */
export type ProcedureDetail = ProcedureSummary & {
  /** The full title from the source, in German. */
  officialTitle: string;
  initiators: LocalizedText[];
  /** Oldest first. */
  steps: ProcedureStep[];
  effects: Effect[];
  /** The explanation says which parts of the law start to apply, in the source's words. */
  entriesIntoForce: { appliesOn: string; explanation: string | null }[];
  printedPapers: PrintedPaper[];
};

/** The body of both requests. A missing attribute is unknown. */
export type ProcedureRequest = { profile: Profile };
