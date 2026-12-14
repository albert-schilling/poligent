# Poligent

Tracks German federal labor-law legislation while it is still in progress, and tells a person whether a given piece of legislation may affect their situation. Terms are in English. Where a term corresponds to a DIP concept, the German DIP name is listed as its alias.

## Legislative process

**Procedure** (DIP: _Vorgang_):
One legislative procedure in the Bundestag, such as a single bill, from introduction to its final outcome.
_Avoid_: Initiative (in DIP, this means who introduced a bill), bill, law (a Procedure is not yet a law)

**Procedure step** (DIP: _Vorgangsposition_):
One step in a Procedure's history with a date, such as a first reading, a committee referral, a vote or a promulgation.
_Avoid_: Event, status entry

**Printed paper** (DIP: _Drucksache_):
An official document of the Bundestag or Bundesrat that belongs to a Procedure. It is an official work (amtliches Werk): we may quote it briefly with a source, but never alter it.
_Avoid_: Document, PDF

**Key document**:
A Printed paper whose full text we analyse for a Procedure: its Bill or its Committee recommendation.
_Avoid_: Main document

**Bill** (DIP: _Gesetzentwurf_):
The Printed paper that contains the proposed law text of a Procedure.
_Avoid_: Draft, proposal

**Committee recommendation** (DIP: _Beschlussempfehlung und Bericht_):
The Printed paper in which the responsible committee recommends how the Bundestag should vote, often with an amended law text.
_Avoid_: Report

**DIP status** (DIP: _Beratungsstand_):
DIP's own free-text label for where a Procedure currently stands. It is raw source data and is never shown to the user without being mapped to a Legislative state first.
_Avoid_: Status (ambiguous with Legislative state)

**Legislative state**:
Our own small, stable classification of where a Procedure stands. It sets how strongly an answer must warn that the outcome is still open. It doesn't say which Chamber the Procedure is in; that comes from its latest Procedure step.

- `INTRODUCED`: a Bill exists, but the Bundestag hasn't referred it to a committee yet. This includes a government bill's first pass in the Bundesrat.
- `IN_DELIBERATION`: the Bundestag has referred the Bill to its committees, or the mediation committee of both chambers ("Vermittlungsausschuss") is working on it.
- `DECISION_READY`: the Committee recommendation is published, and the Bundestag's final vote is pending.
- `PASSED`: the Bundestag has passed the law, but it isn't promulgated yet. The Bundesrat's second pass, signing or promulgation may still be pending. If the law needs the Bundesrat's consent (_zustimmungsbedürftig_), the Bundesrat can still stop it.
- `ENACTED`: the law has been promulgated (see Enacted).
- `MERGED`: the Procedure was merged into another Procedure and continues there. Its outcome is the outcome of that other Procedure.
- `FAILED`: the Procedure ended without its law being promulgated: rejected, withdrawn, declared settled, refused consent by the Bundesrat, or lapsed.
- `UNKNOWN`: we couldn't classify the DIP status. It carries the strongest warning.

_Avoid_: Status, stage, phase

**Chamber**:
The body a Procedure step belongs to: Bundestag or Bundesrat (DIP: _zuordnung_ `BT` or `BR`). A Procedure can be in the Bundesrat both before and after the Bundestag.
_Avoid_: House, parliament

**Enacted**:
The Legislative state of a Procedure whose law has been promulgated. It says nothing about when the law takes effect, which can differ between its articles (see Entry into force), or whether the Constitutional Court later struck it down.
_Avoid_: In force, valid

**Entry into force** (DIP: _Inkrafttreten_):
The date on which some or all of an enacted law starts to apply. One law can have several.
_Avoid_: Effective date, validity

**Status change**:
The appearance of a new Procedure step for a Procedure we track.
_Avoid_: Update, change

**Scope classifier**:
The LLM step that decides whether a Procedure the DIP-tag rule rejected is still a Labor-law procedure, for example an Omnibus bill with one labor article.
_Avoid_: Filter (that is the DIP-tag rule)

**Omnibus bill** (German: _Artikelgesetz_):
A bill that amends several laws at once, one article per law. A labor change can hide in one article of an Omnibus bill about something else.
_Avoid_: Artikelgesetz

**Subject area** (DIP: _Sachgebiet_):
One of about 30 broad topics DIP assigns to a Procedure, such as "Arbeit und Beschäftigung" (labor and employment). A Procedure can have several.
_Avoid_: Category, topic

**Descriptor** (DIP: _Deskriptor_):
A keyword from the Bundestag's controlled thesaurus that DIP indexers attach to a Procedure. It is either a concept (DIP: _Sachbegriff_), a law (DIP: _Rechtsmaterial_) or an institution.
_Avoid_: Tag, keyword

**Central descriptor** (DIP: `fundstelle: true`):
A Descriptor the indexers marked as central to the Procedure. Other Descriptors only appear in passing, for example a law an Omnibus bill changes as a side effect.
_Avoid_: Main descriptor

**Electoral term** (DIP: _Wahlperiode_):
One term of the Bundestag. When a term ends, every unfinished Procedure lapses.
_Avoid_: Legislative period, session

**Lapse** (DIP: _Diskontinuität_):
The ending of every unfinished Procedure at the end of an Electoral term. A lapsed Procedure is `FAILED`.
_Avoid_: Expiry

**Labor-law procedure**:
A legislative Procedure (DIP type "Gesetzgebung") in the current Electoral term that is about labor law. It is one if DIP files it under the Subject area "Arbeit und Beschäftigung", if it has a labor-related Central descriptor, or if our Scope classifier decides so. Only these are tracked.
_Avoid_: Relevant procedure (relevance is per person, see Relevance assessment)

## Personal relevance

**Profile**:
The few facts about a person's situation that we use to judge relevance: exactly one Employment status plus any number of Circumstances. A Profile is not an account.
_Avoid_: User, account, persona

**Employment status**:
A person's single role in working life: employee, self-employed/freelancer, apprentice, civil servant, employer or unemployed/job-seeking.
_Avoid_: Job type, role

**Circumstance**:
A situation that can apply alongside any Employment status: parent or caring for relatives, shift or night work, part-time or mini-job.
_Avoid_: Flag, tag, attribute

**Relevance assessment**:
A grounded judgement of whether a Procedure may affect someone with a given Profile. It consists of a Verdict, its reasoning, and the passages it cites.
_Avoid_: Relevance score, match, confidence

**Affected group**:
An Employment status or Circumstance that a Procedure may affect, with how it affects it, its Impact level and the passage from a Key document that shows it. It is extracted once per Key document, not per person.
_Avoid_: Target group, audience

**Impact level**:
How strongly a Procedure would change things for one Affected group: high, medium or low, set against a fixed rubric when the Affected group is extracted. It ranks and filters the Procedure list, so users see the most important Procedures first. It is not personal; whether a Procedure matters to one person is the Relevance assessment.

- `HIGH`: changes pay, working time, job security or benefits, or adds a duty with sanctions.
- `MEDIUM`: noticeably changes other rights or duties, such as leave, information rights or documentation duties with real effort.
- `LOW`: formal or procedural changes, such as reporting formats, the responsible authority or clarifications.

_Avoid_: Severity, priority, impact score

**Verdict**:
The outcome of a Relevance assessment: relevant, possibly relevant or not relevant. A Verdict without a cited passage can be at most "possibly relevant".
_Avoid_: Score, rating
