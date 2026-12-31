# Poligent

Tracks German federal labor-law legislation while it is still in progress, and tells a person whether a given piece of legislation may affect their situation. Terms are in English. Where a term corresponds to a DIP concept, the German DIP name is listed as its alias.

## Legislative process

**Procedure** (DIP: _Vorgang_):
One legislative procedure in Parliament, such as a single bill, from introduction to its final outcome.
_Avoid_: Initiative (in DIP, this means who introduced a bill), bill, law (a Procedure is not yet a law)

**Initiator** (DIP: _Initiative_):
Who introduced a Procedure's Bill, for example the federal government, a parliamentary group or the Federal Council. A Procedure can have several.
_Avoid_: Initiative, sponsor

**Procedure step** (DIP: _Vorgangsposition_):
One step in a Procedure's history with a date, such as a first reading, a committee referral, a vote or a promulgation.
_Avoid_: Event, status entry

**Printed paper** (DIP: _Drucksache_):
An official document of Parliament or the Federal Council that belongs to a Procedure. It is an official work (amtliches Werk): we may quote it briefly with a source, but never alter it.
_Avoid_: Document, PDF

**Key document**:
A Printed paper whose full text we analyse for a Procedure: Parliament's Bill or Committee recommendation.
_Avoid_: Main document

**Chunk**:
A section of a Key document's text, of at most a few hundred words, with the headings above it, its embedding for search by meaning and its words for keyword search. A search returns chunks as the passages an answer can cite.
_Avoid_: Snippet, segment, passage (a passage is what an answer cites, which may be shorter)

**Heading path**:
The headings above a Chunk, outermost first, such as "Begründung › B. Besonderer Teil › Zu Artikel 1". It is embedded with the Chunk's text and shown with each passage.
_Avoid_: Breadcrumb, section path

**Legal term**:
The word a Bill uses for something people call differently, such as "geringfügige Beschäftigung" for "Minijob". Keyword search looks only for the legal terms of everyday words in the question.
_Avoid_: Synonym

**Bill** (DIP: _Gesetzentwurf_):
The Printed paper that contains the proposed law text of a Procedure.
_Avoid_: Draft, proposal

**Committee recommendation** (DIP: _Beschlussempfehlung und Bericht_):
The Printed paper in which the responsible committee recommends how Parliament should vote, often with an amended law text.
_Avoid_: Report

**DIP status** (DIP: _Beratungsstand_):
DIP's own free-text label for where a Procedure currently stands. It is raw source data and is never shown to the user without being mapped to a Legislative state first.
_Avoid_: Status (ambiguous with Legislative state)

**Legislative state**:
Our own small, stable classification of where a Procedure stands. It sets how strongly an answer must warn that the outcome is still open. It doesn't say which Chamber the Procedure is in; that comes from its latest Procedure step.

- `INTRODUCED`: a Bill exists, but Parliament hasn't referred it to a committee yet. This includes a government bill's first pass in the Federal Council.
- `IN_DELIBERATION`: Parliament has referred the Bill to its committees, or the mediation committee of both chambers ("Vermittlungsausschuss") is working on it.
- `DECISION_READY`: the Committee recommendation is published, and Parliament's final vote is pending.
- `PASSED`: Parliament has passed the law, but it isn't promulgated yet. The Federal Council's second pass, signing or promulgation may still be pending. If the law needs the Federal Council's consent (_zustimmungsbedürftig_), the Federal Council can still stop it.
- `ENACTED`: the law has been promulgated (see Enacted).
- `MERGED`: the Procedure was merged into another Procedure and continues there. Its outcome is the outcome of that other Procedure.
- `FAILED`: the Procedure ended without its law being promulgated: rejected, withdrawn, declared settled, refused consent by the Federal Council, or lapsed.
- `UNKNOWN`: we couldn't classify the DIP status. It carries the strongest warning.

_Avoid_: Status, stage, phase

**Chamber**:
The body a Procedure step belongs to: Parliament or the Federal Council (DIP: _zuordnung_ `BT` or `BR`). A Procedure can be in the Federal Council both before and after Parliament.
_Avoid_: House

**Parliament** (German: _Bundestag_):
The elected Chamber that passes federal laws.
_Avoid_: Bundestag, Diet

**Federal Council** (German: _Bundesrat_):
The Chamber of the federal states. It comments on every Bill and must consent to some laws.
_Avoid_: Bundesrat, upper house

**Enacted**:
The Legislative state of a Procedure whose law has been promulgated. It says nothing about when the law takes effect, which can differ between its articles (see Entry into force), or whether the Constitutional Court later struck it down.
_Avoid_: In force, valid

**Entry into force** (DIP: _Inkrafttreten_):
The date on which some or all of an enacted law starts to apply. One law can have several.
_Avoid_: Effective date, validity

**Status change**:
The appearance of a new Procedure step for a Procedure we track.
_Avoid_: Update, change

**Scope rule**:
The deterministic rule that decides from a source's tags whether a Procedure is a Labor-law procedure. For DIP: the Subject area "Arbeit und Beschäftigung" or a labor-related Central descriptor. Its lists live in the scope rules file in the repo, together with manual inclusions and exclusions.
_Avoid_: DIP-tag rule, labor-law filter, filter

**Scope classifier**:
The LLM step that decides whether a Procedure the Scope rule rejected is still a Labor-law procedure, for example an Omnibus bill with one labor article.
_Avoid_: Filter

**Omnibus bill** (German: _Artikelgesetz_):
A bill that amends several laws at once, one article per law. A labor change can hide in one article of an Omnibus bill about something else.
_Avoid_: Artikelgesetz

**Subject area** (DIP: _Sachgebiet_):
One of about 30 broad topics DIP assigns to a Procedure, such as "Arbeit und Beschäftigung" (labor and employment). A Procedure can have several.
_Avoid_: Category, topic

**Descriptor** (DIP: _Deskriptor_):
A keyword from DIP's controlled thesaurus that DIP indexers attach to a Procedure. It is a concept (DIP: _Sachbegriff_), a law (DIP: _Rechtsmaterial_), an institution, a place, a person or a free keyword.
_Avoid_: Tag, keyword (keyword search means the full-text search of Chunks)

**Central descriptor** (DIP: `fundstelle: true`):
A Descriptor the indexers marked as central to the Procedure. Other Descriptors only appear in passing, for example a law an Omnibus bill changes as a side effect.
_Avoid_: Main descriptor

**Electoral term** (DIP: _Wahlperiode_):
One term of Parliament. When a term ends, every unfinished Procedure lapses.
_Avoid_: Legislative period, session

**Lapse** (DIP: _Diskontinuität_):
The ending of every unfinished Procedure at the end of an Electoral term. A lapsed Procedure is `FAILED`.
_Avoid_: Expiry

**Labor-law procedure**:
A legislative Procedure (DIP type "Gesetzgebung") in the current Electoral term that is about labor law. It is one if the Scope rule accepts it (the Subject area "Arbeit und Beschäftigung" or a labor-related Central descriptor), if our Scope classifier decides so, or if it is included by hand. Only these are tracked.
_Avoid_: Relevant procedure (relevance is per person, see Relevance assessment)

## Personal relevance

**Profile**:
The few facts about a person's situation that we use to judge relevance: values for some Profile attributes. A missing value means unknown. A Profile is not an account.
_Avoid_: User, account, persona

**Profile attribute**:
One kind of fact a Profile can hold, with a type: pick one, pick several, yes or no, or a number. We define the list, for example Employment, Education, company size, job-seeking, retired or caring for relatives. Each belongs to a category (base, work, education or family), and some only make sense once another has a value: company size needs an Employment. The LLM may only describe Affected groups with these, and with the age, which follows from the birth year.
_Avoid_: Trait, condition, Circumstance, field

**Employment**:
The Profile attribute for how a person works. Several can apply at once: employee, intern, civil servant, self-employed/freelancer, employer. Job-seeking and retired are separate yes/no attributes, because they can come with work.
_Avoid_: Employment status, job type, role

**Education**:
The Profile attribute for the one stage of education or training a person is in, if any: pupil, apprentice, dual student or student.
_Avoid_: Training status

**Relevance assessment**:
A grounded judgement of whether a Procedure may affect someone with a given Profile. It consists of a Verdict, its reasoning, and the passages it cites: up to three sentences of each, copied word for word.
_Avoid_: Relevance score, confidence, Match (that is the result computed in code)

**Criterion**:
One condition on one Profile attribute, for example "company size at least 50" or "not in the public sector". The Criteria of a group must all hold.
_Avoid_: Rule, filter

**Affected group**:
Whom a law addresses, as a unique set of Criteria that must all hold, for example "employers with 50 or more staff". It exists once and is shared by every Procedure that addresses it. It says nothing about how they are affected; that is the Effect.
_Avoid_: Target group, audience

**Effect**:
How one Procedure affects one Affected group, extracted once per Key document, not per person: what changes for them, its Impact level, the passage that shows it and a quote of whom the law addresses. It exists whenever the law text changes a right, duty, entitlement or protection of the group, directly or through someone else's duty. Economic consequences the text doesn't state are not Effects. It is not fully mapped if the law addresses a narrower group than our Profile attributes can express.
_Avoid_: Impact (ambiguous with Impact level), consequence

**Effect extraction**:
The LLM step that reads each Key document once, part by part, and lists its Effects.
_Avoid_: Analysis

**Match**:
The result of comparing a Profile with an Affected group, in code and without an LLM: yes, possibly or no. "Possibly" if the Profile lacks a value the group needs, if its range spans a threshold, or if the Effect isn't fully mapped.
_Avoid_: Verdict (that is the chat's LLM judgement), score

**Impact level**:
How strongly a Procedure would change things for one Affected group, set per Effect: high, medium or low, set against a fixed rubric when the Effect is extracted. It ranks and filters the Procedure list, so users see the most important Procedures first. It is not personal; whether a Procedure matters to one person is the Relevance assessment.

- `HIGH`: changes pay, working time, job security or benefits, or adds a duty with sanctions.
- `MEDIUM`: noticeably changes other rights or duties, such as leave, information rights or documentation duties with real effort.
- `LOW`: formal or procedural changes, such as reporting formats, the responsible authority or clarifications.

_Avoid_: Severity, priority, impact score

**Verdict**:
The outcome of a Relevance assessment: relevant, possibly relevant or not relevant. A Verdict without a cited passage can be at most "possibly relevant".
_Avoid_: Score, rating
