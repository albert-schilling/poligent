import type { Effect, ImpactLevel, Match, ProcedureDetail } from "#/procedures/procedure.ts";
import type { Profile } from "#/profile/profile.ts";
import { checkCriterion, matchEffect } from "./matching.ts";
import type { SampleEffect, SampleProcedure } from "./sample-procedures.ts";

/** What Effects and Procedures are ranked by. */
type Relevance = { match: Match; impactLevel: ImpactLevel };

/** The order of the list, best Match first. */
const MATCH_RANKS: Record<Match, number> = { YES: 0, POSSIBLY: 1, NO: 2 };

/** The order within the same Match, strongest first. */
const IMPACT_RANKS: Record<ImpactLevel, number> = { HIGH: 0, MEDIUM: 1, LOW: 2 };

/** Returns the Procedures by Match, then by Impact level, then the last updated first. */
export function listProcedures(
  procedures: readonly SampleProcedure[],
  profile: Profile,
): ProcedureDetail[] {
  return procedures
    .map((procedure) => matchProcedure(procedure, profile))
    .toSorted((a, b) => compareRelevance(a, b) || b.updatedOn.localeCompare(a.updatedOn));
}

/** Compares one Procedure and its Effects with the Profile. */
export function matchProcedure(procedure: SampleProcedure, profile: Profile): ProcedureDetail {
  const effects = procedure.effects.map((effect) => compareEffect(effect, profile));
  const [mostRelevant] = effects.toSorted(compareRelevance);
  const latestStep = procedure.steps.at(-1);

  if (!mostRelevant || !latestStep) throw new Error(`${procedure.id} lacks an Effect or a step`);

  const { match, impactLevel } = mostRelevant;

  return { ...procedure, match, impactLevel, latestStep, effects };
}

/** Sorts Effects or Procedures by Match, then by Impact level. */
function compareRelevance(a: Relevance, b: Relevance): number {
  return (
    MATCH_RANKS[a.match] - MATCH_RANKS[b.match] ||
    IMPACT_RANKS[a.impactLevel] - IMPACT_RANKS[b.impactLevel]
  );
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
