import { describe, expect, test } from "vitest";
import type { ChatRequest } from "#/chat/chat-answer.ts";
import type { LegislativeState } from "#/procedures/procedure.ts";
import type { Profile } from "#/profile/profile.ts";
import { answerQuestion } from "./answer-question.ts";
import { listProcedures, matchProcedure } from "./procedure-matches.ts";
import { SAMPLE_PROCEDURES } from "./sample-procedures.ts";

/** An employee who meets no special Criterion but the company size. */
const EMPLOYEE: Profile = {
  employment: ["EMPLOYEE"],
  education: "NONE",
  companySize: { min: 300, max: 300 },
  publicSector: false,
  caringForRelatives: false,
};

function findSample(id: string) {
  const sample = SAMPLE_PROCEDURES.find((candidate) => candidate.id === id);
  if (!sample) throw new Error(`No sample ${id}`);

  return sample;
}

function ask(question: string, request: Partial<ChatRequest> = {}) {
  return answerQuestion(SAMPLE_PROCEDURES, {
    question,
    language: "de",
    procedureId: null,
    profile: EMPLOYEE,
    ...request,
  });
}

describe("the sample Procedures", () => {
  test("cover every Legislative state", () => {
    const states: Record<LegislativeState, true> = {
      INTRODUCED: true,
      IN_DELIBERATION: true,
      DECISION_READY: true,
      PASSED: true,
      ENACTED: true,
      MERGED: true,
      FAILED: true,
      UNKNOWN: true,
    };

    expect(SAMPLE_PROCEDURES.map((sample) => sample.legislativeState).toSorted()).toEqual(
      Object.keys(states).toSorted(),
    );
  });

  test("are marked as samples and link to no real Printed paper", () => {
    for (const { officialTitle, effects, printedPapers } of SAMPLE_PROCEDURES) {
      expect(officialTitle).toMatch(/^Muster: /);

      for (const paper of [...printedPapers, ...effects.map(({ citation }) => citation)]) {
        expect(paper.documentNumber).toMatch(/^Muster /);
        expect(paper.pdfUrl).toMatch(/^https:\/\/example\.org\//);
      }
    }
  });
});

describe("listProcedures", () => {
  test("ranks by Match, then Impact level, then the last update", () => {
    const ranking = listProcedures(SAMPLE_PROCEDURES, EMPLOYEE).map(
      ({ id, match, impactLevel }) => `${match} ${impactLevel} ${id}`,
    );

    expect(ranking).toEqual([
      "YES HIGH working-time",
      "YES MEDIUM pay-transparency",
      "POSSIBLY HIGH minimum-wage",
      "POSSIBLY LOW agency-work",
      "NO MEDIUM parental-leave",
      "NO MEDIUM apprentice-pay",
      "NO MEDIUM care-leave",
      "NO LOW internship-pay",
    ]);
  });

  test("matches everything possibly without any answers", () => {
    const matches = listProcedures(SAMPLE_PROCEDURES, {}).map(({ match }) => match);

    expect(new Set(matches)).toEqual(new Set(["POSSIBLY"]));
  });
});

test("matchProcedure takes the best Match of several Effects and explains each", () => {
  const procedure = matchProcedure(findSample("minimum-wage"), { employment: ["EMPLOYER"] });

  expect(procedure.match).toBe("YES");
  expect(procedure.effects.map(({ match }) => match)).toEqual(["NO", "YES"]);
  expect(procedure.effects[0]?.affectedGroup.criteria).toEqual([
    { attribute: "employment", operator: "CONTAINS", value: "EMPLOYEE", result: "NO" },
  ]);
});

describe("answerQuestion", () => {
  test("gives a Verdict with a citation for a topic", () => {
    expect(ask("Muss ich meine Arbeitszeit anders erfassen?").result).toMatchObject({
      outcome: "ASSESSED",
      verdict: "RELEVANT",
      citations: [{ documentNumber: "Muster 21/1", procedureIds: ["working-time"] }],
      procedures: [{ id: "working-time", legislativeState: "IN_DELIBERATION" }],
    });
  });

  test.each([
    ["minimum-wage", "POSSIBLY_RELEVANT"],
    ["care-leave", "NOT_RELEVANT"],
  ])("limits the answer to the Procedure %s: %s", (procedureId, verdict) => {
    expect(ask("Gilt das für mich?", { procedureId }).result).toMatchObject({
      verdict,
      procedures: [{ id: procedureId }],
    });
  });

  test.each(["Welche Vorhaben könnten mich betreffen?", "Which bills could affect me?"])(
    "answers the broad question %j with the best Matches",
    (question) => {
      expect(ask(question).result).toMatchObject({
        procedures: [{ id: "working-time" }, { id: "pay-transparency" }, { id: "minimum-wage" }],
      });
    },
  );

  test.each<[string, Profile, string[]]>([
    [
      "MERGED",
      { ...EMPLOYEE, companySize: { min: 10, max: 49 } },
      ["working-time", "minimum-wage"],
    ],
    ["FAILED", { employment: ["INTERN"], education: "APPRENTICE" }, ["apprentice-pay"]],
  ])("leaves %s Procedures out of a broad question, but not ENACTED ones", (_, profile, ids) => {
    const { result } = ask("Welche Vorhaben könnten mich betreffen?", { profile });

    expect(result).toMatchObject({ procedures: ids.map((id) => ({ id })) });
  });

  test.each([
    ["Was wird aus der Leiharbeit?", null, "agency-work", "MERGED"],
    ["Gilt das für mich?", "internship-pay", "internship-pay", "FAILED"],
  ])("answers %j (Procedure: %s) with %s, which is %s", (question, procedureId, id, state) => {
    expect(ask(question, { procedureId }).result).toMatchObject({
      procedures: [{ id, legislativeState: state }],
    });
  });

  test("doesn't take a part of a word for a topic", () => {
    expect(ask("Wird mein Gehalt transparenter?").result).toMatchObject({
      procedures: [{ id: "pay-transparency" }],
    });
  });

  test("finds nothing for another subject", () => {
    expect(ask("How do I bake bread?", { language: "en" })).toEqual({
      text: "None of the sample bills matches this question.",
      result: { outcome: "NOTHING_FOUND" },
    });
  });
});
