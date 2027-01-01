import type {
  Effect,
  ImpactLevel,
  Match,
  ProcedureDetail,
  ProcedureSummary,
} from "#/procedures/procedure.ts";
import type { Profile } from "#/profile/profile.ts";
import { bestMatch, checkCriterion, matchEffect } from "./matching.ts";
import type { SampleEffect, SampleProcedure } from "./sample-procedures.ts";

/** The order of the list, best Match first. */
const MATCH_RANKS: Record<Match, number> = { YES: 0, POSSIBLY: 1, NO: 2 };

/** The order within the same Match, strongest first. */
const IMPACT_RANKS: Record<ImpactLevel, number> = { HIGH: 0, MEDIUM: 1, LOW: 2 };

/** Returns the Procedures by Match, then by Impact level, then the last updated first. */
export function listProcedures(
  procedures: readonly SampleProcedure[],
  profile: Profile,
): ProcedureSummary[] {
  return procedures
    .map((procedure) => summarize(matchProcedure(procedure, profile)))
    .toSorted(
      (a, b) =>
        MATCH_RANKS[a.match] - MATCH_RANKS[b.match] ||
        IMPACT_RANKS[a.impactLevel] - IMPACT_RANKS[b.impactLevel] ||
        b.updatedOn.localeCompare(a.updatedOn),
    );
}

/** Compares one Procedure and its Effects with the Profile. */
export function matchProcedure(procedure: SampleProcedure, profile: Profile): ProcedureDetail {
  const effects = procedure.effects.map((effect) => compareEffect(effect, profile));
  const match = bestMatch(effects.map((effect) => effect.match));
  const impactLevels = effects
    .filter((effect) => effect.match === match)
    .map((effect) => effect.impactLevel)
    .toSorted((a, b) => IMPACT_RANKS[a] - IMPACT_RANKS[b]);
  const [impactLevel] = impactLevels;
  const latestStep = procedure.steps.at(-1);

  if (!impactLevel || !latestStep) throw new Error(`${procedure.id} lacks an Effect or a step`);

  return { ...procedure, match, impactLevel, latestStep, effects };
}

/** Adds the Match, and the result of each Criterion that explains it. */
function compareEffect(effect: SampleEffect, profile: Profile): Effect {
  const criteria = effect.affectedGroup.criteria.map((criterion) => ({
    ...criterion,
    result: checkCriterion(criterion, profile),
  }));
  const results = criteria.map(({ result }) => result);

  return {
    ...effect,
    affectedGroup: { ...effect.affectedGroup, criteria },
    match: matchEffect(results, effect.isFullyMapped),
  };
}

/** Keeps only what the list shows, as the backend does. */
function summarize(procedure: ProcedureDetail): ProcedureSummary {
  const { id, title, summary, legislativeState, match, impactLevel, latestStep, updatedOn } =
    procedure;

  return { id, title, summary, legislativeState, match, impactLevel, latestStep, updatedOn };
}
