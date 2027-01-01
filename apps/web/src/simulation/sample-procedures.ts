import type {
  Criterion,
  Effect,
  LocalizedText,
  ProcedureDetail,
  ProcedureStep,
} from "#/procedures/procedure.ts";

/** An Affected group as the backend stores it: Criteria that must all hold. */
type AffectedGroup = { name: LocalizedText; criteria: Criterion[] };

/** An Effect before it is compared with a Profile. */
export type SampleEffect = Omit<Effect, "affectedGroup" | "match"> & {
  affectedGroup: AffectedGroup;
};

/** A Procedure before it is compared with a Profile. */
export type SampleProcedure = Omit<
  ProcedureDetail,
  "match" | "impactLevel" | "latestStep" | "effects"
> & { effects: SampleEffect[] };

/** The Criterion that several groups share. */
const IS_EMPLOYEE: Criterion = { attribute: "employment", operator: "CONTAINS", value: "EMPLOYEE" };

/** The Affected groups, each shared by every Procedure that addresses it. */
const AFFECTED_GROUPS = {
  employees: {
    name: { de: "Arbeitnehmerinnen und Arbeitnehmer", en: "Employees" },
    criteria: [IS_EMPLOYEE],
  },

  employers: {
    name: { de: "Arbeitgeber", en: "Employers" },
    criteria: [{ attribute: "employment", operator: "CONTAINS", value: "EMPLOYER" }],
  },

  largeCompanyEmployees: {
    name: {
      de: "Beschäftigte in Unternehmen ab 250 Mitarbeitenden",
      en: "Employees at companies with at least 250 staff",
    },
    criteria: [IS_EMPLOYEE, { attribute: "companySize", operator: "GTE", value: 250 }],
  },

  publicSectorEmployees: {
    name: { de: "Beschäftigte im öffentlichen Dienst", en: "Employees in the public sector" },
    criteria: [IS_EMPLOYEE, { attribute: "publicSector", operator: "EQ", value: true }],
  },

  caringEmployees: {
    name: { de: "Pflegende Beschäftigte", en: "Employees with caring responsibilities" },
    criteria: [IS_EMPLOYEE, { attribute: "caringForRelatives", operator: "EQ", value: true }],
  },

  apprentices: {
    name: { de: "Auszubildende", en: "Apprentices" },
    criteria: [{ attribute: "education", operator: "EQ", value: "APPRENTICE" }],
  },

  dualStudents: {
    name: { de: "Dual Studierende", en: "Dual students" },
    criteria: [{ attribute: "education", operator: "EQ", value: "DUAL_STUDENT" }],
  },

  interns: {
    name: { de: "Personen im Praktikum", en: "Interns" },
    criteria: [{ attribute: "employment", operator: "CONTAINS", value: "INTERN" }],
  },
} satisfies Record<string, AffectedGroup>;

/** The kinds of Procedure steps in the sample, with their Chamber. */
const STEPS = {
  introduction: {
    title: { de: "Gesetzentwurf eingebracht", en: "Bill introduced" },
    chamber: "PARLIAMENT",
  },
  referral: {
    title: { de: "An den Ausschuss überwiesen", en: "Referred to committee" },
    chamber: "PARLIAMENT",
  },
  recommendation: {
    title: { de: "Beschlussempfehlung liegt vor", en: "Committee recommendation issued" },
    chamber: "PARLIAMENT",
  },
  adoption: {
    title: { de: "Gesetz beschlossen", en: "Law passed" },
    chamber: "PARLIAMENT",
  },
  federalCouncil: {
    title: { de: "Beratung im Bundesrat", en: "Considered by the Federal Council" },
    chamber: "FEDERAL_COUNCIL",
  },
  promulgation: {
    title: {
      de: "Im Bundesgesetzblatt verkündet",
      en: "Promulgated in the Federal Law Gazette",
    },
    chamber: null,
  },
  merger: {
    title: { de: "Mit anderem Vorhaben zusammengeführt", en: "Merged with another bill" },
    chamber: "PARLIAMENT",
  },
  rejection: {
    title: { de: "Gesetzentwurf abgelehnt", en: "Bill rejected" },
    chamber: "PARLIAMENT",
  },
} satisfies Record<string, Pick<ProcedureStep, "title" | "chamber">>;

/** One Effect of a sample Procedure. It describes the same change as the summary unless it says otherwise. */
type EffectInput = Pick<SampleEffect, "affectedGroup" | "impactLevel"> &
  Partial<Pick<SampleEffect, "description" | "isFullyMapped">> & { quote: string };

/** What differs between the sample Procedures. */
type SampleInput = Pick<
  SampleProcedure,
  "id" | "title" | "summary" | "legislativeState" | "officialTitle"
> & {
  /** Each step's kind and day, oldest first. */
  steps: [[keyof typeof STEPS, string], ...[keyof typeof STEPS, string][]];
  effects: EffectInput[];
  entriesIntoForce?: SampleProcedure["entriesIntoForce"];
};

/**
 * Fills in what the sample Procedures share. The Printed papers are marked as samples ("Muster") and
 * link to a domain reserved for examples, so nobody takes an invented quote for a real one.
 */
function createSample(
  { effects, steps, entriesIntoForce = [], ...input }: SampleInput,
  index: number,
): SampleProcedure {
  const documentNumber = `Muster 21/${index + 1}`;
  const pdfUrl = `https://example.org/muster-21-${index + 1}.pdf`;

  return {
    ...input,
    officialTitle: `Muster: ${input.officialTitle}`,
    initiators: [{ de: "Bundesregierung", en: "Federal Government" }],
    steps: steps.map(([kind, occurredOn]) => ({
      id: `${input.id}-${kind}`,
      occurredOn,
      ...STEPS[kind],
    })),
    updatedOn: (steps.at(-1) ?? steps[0])[1],
    effects: effects.map(({ quote, ...effect }) => ({
      description: input.summary,
      isFullyMapped: true,
      citation: { quote, documentNumber, pdfUrl },
      ...effect,
    })),
    entriesIntoForce,
    printedPapers: [{ documentType: "BILL", chamber: "PARLIAMENT", documentNumber, pdfUrl }],
  };
}

/** Invented Procedures, one for each Legislative state. */
export const SAMPLE_PROCEDURES: readonly SampleProcedure[] = (
  [
    {
      id: "working-time",
      title: { de: "Arbeitszeit digital erfassen", en: "Digital recording of working time" },
      summary: {
        de: "Beginn, Ende und Dauer Ihrer täglichen Arbeitszeit könnten künftig elektronisch erfasst werden.",
        en: "The start, end and duration of your daily working time could be recorded electronically.",
      },
      officialTitle:
        "Entwurf eines Gesetzes zur Änderung des Arbeitszeitgesetzes und zur Einführung einer allgemeinen Pflicht zur elektronischen Erfassung der täglichen Arbeitszeit",
      legislativeState: "IN_DELIBERATION",
      steps: [
        ["introduction", "2026-01-14"],
        ["referral", "2026-03-12"],
      ],
      effects: [
        {
          affectedGroup: AFFECTED_GROUPS.employees,
          impactLevel: "HIGH",
          quote:
            "Der Arbeitgeber ist verpflichtet, Beginn, Ende und Dauer der täglichen Arbeitszeit der Arbeitnehmer jeweils am Tag der Arbeitsleistung elektronisch aufzuzeichnen.",
        },
      ],
    },
    {
      id: "minimum-wage",
      title: { de: "Anpassung des Mindestlohns", en: "Minimum wage adjustment" },
      summary: {
        de: "Die gesetzliche Lohnuntergrenze könnte angehoben werden.",
        en: "The statutory minimum hourly wage could increase.",
      },
      officialTitle: "Entwurf eines Gesetzes zur Anpassung des Mindestlohns",
      legislativeState: "DECISION_READY",
      steps: [
        ["introduction", "2026-01-15"],
        ["referral", "2026-02-04"],
        ["recommendation", "2026-03-05"],
      ],
      effects: [
        {
          // No Profile attribute says who earns the minimum wage.
          affectedGroup: AFFECTED_GROUPS.employees,
          isFullyMapped: false,
          impactLevel: "HIGH",
          quote:
            "Arbeitnehmerinnen und Arbeitnehmer haben Anspruch auf Zahlung eines Arbeitsentgelts mindestens in Höhe des angepassten Mindestlohns.",
        },
        {
          affectedGroup: AFFECTED_GROUPS.employers,
          description: {
            de: "Arbeitgeber müssten mindestens den höheren Mindestlohn zahlen.",
            en: "Employers would have to pay at least the higher minimum wage.",
          },
          impactLevel: "HIGH",
          quote:
            "Der Arbeitgeber ist verpflichtet, mindestens den angepassten Mindestlohn zu zahlen.",
        },
      ],
    },
    {
      id: "pay-transparency",
      title: { de: "Mehr Transparenz beim Gehalt", en: "More pay transparency" },
      summary: {
        de: "Sie könnten leichter erfahren, nach welchen Kriterien Ihr Gehalt festgelegt wird.",
        en: "It could become easier to find out how your pay is set.",
      },
      officialTitle: "Entwurf eines Gesetzes zur Förderung der Entgelttransparenz",
      legislativeState: "INTRODUCED",
      steps: [["introduction", "2026-02-26"]],
      effects: [
        {
          affectedGroup: AFFECTED_GROUPS.largeCompanyEmployees,
          impactLevel: "MEDIUM",
          quote:
            "Beschäftigte haben zur Überprüfung der Einhaltung des Entgeltgleichheitsgebots einen individuellen Auskunftsanspruch.",
        },
      ],
    },
    {
      id: "parental-leave",
      title: {
        de: "Flexiblere Elternzeit im öffentlichen Dienst",
        en: "More flexible parental leave in the public sector",
      },
      summary: {
        de: "Beschäftigte im öffentlichen Dienst könnten ihre Elternzeit flexibler aufteilen.",
        en: "Public-sector employees could split their parental leave more flexibly.",
      },
      officialTitle:
        "Entwurf eines Gesetzes zur Flexibilisierung der Elternzeit im öffentlichen Dienst",
      legislativeState: "PASSED",
      steps: [
        ["introduction", "2025-12-10"],
        ["referral", "2026-01-16"],
        ["recommendation", "2026-02-04"],
        ["adoption", "2026-02-12"],
      ],
      effects: [
        {
          affectedGroup: AFFECTED_GROUPS.publicSectorEmployees,
          impactLevel: "MEDIUM",
          quote: "Die Elternzeit kann auf mehrere Zeitabschnitte verteilt werden.",
        },
      ],
    },
    {
      id: "apprentice-pay",
      title: { de: "Mindestausbildungsvergütung", en: "Minimum apprenticeship pay" },
      summary: {
        de: "Die Mindestvergütung für Auszubildende wird angepasst.",
        en: "The minimum payment for apprentices is adjusted.",
      },
      officialTitle: "Entwurf eines Gesetzes zur Anpassung der Mindestausbildungsvergütung",
      legislativeState: "ENACTED",
      steps: [
        ["introduction", "2025-09-10"],
        ["referral", "2025-09-25"],
        ["recommendation", "2025-10-22"],
        ["adoption", "2025-11-06"],
        ["federalCouncil", "2025-11-21"],
        ["promulgation", "2025-12-12"],
      ],
      effects: [
        {
          affectedGroup: AFFECTED_GROUPS.apprentices,
          impactLevel: "MEDIUM",
          quote: "Ausbildende haben Auszubildenden eine angemessene Vergütung zu gewähren.",
        },
        {
          affectedGroup: AFFECTED_GROUPS.dualStudents,
          impactLevel: "MEDIUM",
          quote: "Satz 1 gilt für dual Studierende entsprechend.",
        },
      ],
      entriesIntoForce: [{ appliesOn: "2026-01-01", explanation: null }],
    },
    {
      id: "agency-work",
      title: { de: "Regeln für Leiharbeit", en: "Rules for temporary agency work" },
      summary: {
        de: "Ein Vorschlag zur Dauer von Leiharbeit ging in einem anderen Vorhaben auf.",
        en: "A proposal on the duration of agency work was merged into another bill.",
      },
      officialTitle: "Entwurf eines Gesetzes zur Änderung des Arbeitnehmerüberlassungsgesetzes",
      legislativeState: "MERGED",
      steps: [
        ["introduction", "2025-09-29"],
        ["referral", "2025-10-09"],
        ["merger", "2025-11-13"],
      ],
      effects: [
        {
          // No Profile attribute says who works for an agency.
          affectedGroup: AFFECTED_GROUPS.employees,
          isFullyMapped: false,
          impactLevel: "LOW",
          quote: "Die Überlassung von Arbeitnehmern erfolgt vorübergehend.",
        },
      ],
    },
    {
      id: "internship-pay",
      title: { de: "Vergütung im Praktikum", en: "Internship pay" },
      summary: {
        de: "Ein Vorschlag zur Vergütung von Pflichtpraktika wurde abgelehnt.",
        en: "A proposal to require pay for mandatory internships was rejected.",
      },
      officialTitle: "Entwurf eines Gesetzes zur Vergütung von Pflichtpraktika",
      legislativeState: "FAILED",
      steps: [
        ["introduction", "2025-09-19"],
        ["referral", "2025-10-08"],
        ["rejection", "2025-11-06"],
      ],
      effects: [
        {
          // No Profile attribute says whether an internship is mandatory.
          affectedGroup: AFFECTED_GROUPS.interns,
          isFullyMapped: false,
          impactLevel: "LOW",
          quote:
            "Pflichtpraktika sind Praktika, die aufgrund einer Ausbildungsordnung verpflichtend sind.",
        },
      ],
    },
    {
      id: "care-leave",
      title: { de: "Freistellung zur Angehörigenpflege", en: "Time off to care for relatives" },
      summary: {
        de: "Beschäftigte könnten für akute Pflegeaufgaben länger freigestellt werden.",
        en: "Employees could get more time off for urgent caring responsibilities.",
      },
      officialTitle: "Entwurf eines Gesetzes zur Freistellung für die Pflege von Angehörigen",
      legislativeState: "UNKNOWN",
      steps: [["introduction", "2025-09-24"]],
      effects: [
        {
          affectedGroup: AFFECTED_GROUPS.caringEmployees,
          impactLevel: "MEDIUM",
          quote:
            "Beschäftigte haben das Recht, der Arbeit fernzubleiben, wenn dies erforderlich ist, um eine bedarfsgerechte Pflege zu organisieren.",
        },
      ],
    },
  ] satisfies SampleInput[]
).map(createSample);
