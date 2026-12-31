# DIP ingestion: sync, Scope rule and Legislative state mapping (draft)

Status: draft, based on `tools/explore_dip_states.py` runs on 2026-12-09 against Gesetzgebung Procedures in Electoral terms 18 to 21 (spec v1.5). Electoral term 21 has 463 Procedures.

## Incremental sync

The DIP API has no change events: no webhooks, no feed and no streaming. It does have `f.aktualisiert.start` ("updated since") on `/vorgang` and `/vorgangsposition`. We poll it daily and diff against our own data.

### Findings (live test on 2026-12-09)

- Since the day before, 12 Procedures and 26 Procedure steps in term 21 had been updated.
- Updating a step often leaves its Procedure's `aktualisiert` unchanged (3 of 6 samples). Polling `/vorgang` alone misses changes.
- "Updated" does not mean "new". A step dated July 2025 got a new `aktualisiert`, probably a correction.
- Deletions are not reported.

### Overview

```mermaid
flowchart TD
    start([Daily scheduled run]) --> q1["GET /vorgang<br/>f.aktualisiert.start = high-water mark - 1 day"]
    start --> q2["GET /vorgangsposition<br/>f.aktualisiert.start = high-water mark - 1 day"]
    q1 --> merge[Merge Procedure IDs]
    q2 --> merge
    merge --> refetch["Re-fetch each Procedure<br/>and all its steps"]
    refetch --> index[Update ID index of all in-scope<br/>Procedures and steps]
    index --> filter{Scope rule<br/>applied locally}
    filter -- yes --> diff{Diff by DIP ID}
    filter -- no --> classifier{"Scope classifier<br/>(LLM, cached)"}
    classifier -- yes --> diff
    classifier -- no --> skip[Keep only in the ID index]
    diff -- new step --> change[Record Status change]
    diff -- changed step --> fix[Silent correction]
    diff -- changed status or verkuendung --> state[Remap Legislative state]
    change --> hand["Call the legislation module<br/>to save the changes"]
    fix --> hand
    state --> hand
    hand --> recon{"Count check:<br/>DIP numFound = rows in ID index?"}
    skip --> recon
    recon -- equal --> mark[Save high-water mark]
    recon -- counts differ --> bisect["List all in-scope IDs from DIP<br/>and compare with the index"]
    bisect --> remove["Fetch missing IDs, remove deleted ones,<br/>call the legislation module"]
    remove --> mark
```

`legislation` is the backend module that owns Procedures, Procedure steps and Legislative states ([ADR 0005](../adr/0005-modular-monolith-with-spring-modulith.md)). `ingestion` only talks to DIP and translates its data into our own model. It passes the result to `legislation` by calling a Kotlin interface that `legislation` exposes. That is an ordinary in-process method call, not HTTP.

The first backfill pages through all Gesetzgebung Procedures of the term and their steps, then fills the ID index. After that only the daily run is needed.

### Daily sync

1. Query `/vorgang` and `/vorgangsposition` with `f.wahlperiode=21`, `f.vorgangstyp=Gesetzgebung` and `f.aktualisiert.start` set to the stored high-water mark minus one day of overlap.
2. Merge the Procedure IDs from both results. Re-fetch those Procedures and all their steps.
3. Update the ID index. It is a small table in `ingestion` (`source_records`) with the DIP ID, the Procedure ID and `aktualisiert` of every in-scope Procedure and step, labor law or not.
4. Apply the Scope rule locally, and the Scope classifier to the Procedures it rejects. A Procedure can start or stop matching.
5. Diff tracked Procedures against the database:
   - A step ID we haven't stored is a Status change.
   - A known step with changed content is a correction. Update it without a Status change.
   - A changed DIP status, `verkuendung` or `inkrafttreten` updates the Procedure and its Legislative state.
6. Run the count check for deletions, see below.
7. Store the latest `aktualisiert` seen as the new high-water mark in `sync_state`.

Diffing by DIP IDs keeps the sync idempotent, so overlapping windows and re-runs create no duplicate Status changes.

### Deletions: count check instead of a full refresh

DIP doesn't report deletions, and we haven't seen one yet. A full refresh would grow with the data: term 21 has 21,149 Procedures and 35,495 steps of all types, about 570 pages. The count check costs one request per scope, whatever the size:

1. Read `numFound` from the first result page of steps with `f.wahlperiode` and `f.vorgangstyp`. Do the same for Procedures.
2. Compare it with the number of rows in the ID index. The daily sync has already added every new ID, so equal counts mean nothing was deleted. A deletion plus a new step on the same day doesn't hide anything: the new step is already in the index, so the index has one row more than DIP.
3. If the counts differ in either direction, list all in-scope IDs from DIP. Remove the ones DIP no longer has, and fetch the ones we missed. DIP having more means our sync missed a new step, which is a bug worth an alert. For term 21 Gesetzgebung that is about 50 pages, and it only runs when a deletion happened. If the scope grows a lot, narrow down by `f.datum` ranges first and list only the ranges whose counts differ.

The check can be fooled only if, on the same day, the sync misses a new step and DIP deletes another one. That needs two independent faults at once, and the cost is small: a stale step stays in a Procedure's history. The Legislative state isn't affected, because it comes from the DIP status and `verkuendung`, not from the steps. We count mismatches as a metric to see how often deletions really happen.

A deleted step of a Procedure that the daily sync re-fetches also shows up directly in its step diff.

### API client rules

DIP publishes no rate limits. Our volume is low: under 20 requests a day, and about 50 for the first backfill of term 21 Gesetzgebung. The client stays polite anyway:

- one request at a time with about 1 second between them, never parallel
- back off on 429 and 5xx errors and respect `Retry-After`
- a clear `User-Agent` with no personal data
- store raw responses, which also gives the recorded WireMock fixtures for tests
- the public key is shared by everyone. A personal key from the Parlamentsdokumentation is cleaner if Poligent ever runs publicly and continuously.

## Legislative state mapping

The rules apply in this order:

1. A filled `verkuendung` always means `ENACTED`.
2. A Procedure from a past Electoral term that has no final DIP status is `FAILED` (Lapse). Old terms keep stale DIP statuses such as "Den Ausschüssen zugewiesen".
3. Otherwise the table below applies. A DIP status that isn't in the table is `UNKNOWN`.

| DIP status                                          | Legislative state | Count in term 21 | Note                                                                                                                                                                                                                                                                                                                           |
| --------------------------------------------------- | ----------------- | ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Noch nicht beraten                                  | `INTRODUCED`      | 25               |                                                                                                                                                                                                                                                                                                                                |
| Dem Bundestag zugeleitet - Noch nicht beraten       | `INTRODUCED`      | 50               |                                                                                                                                                                                                                                                                                                                                |
| Dem Bundesrat zugeleitet - Noch nicht beraten       | `INTRODUCED`      | 2                | Government bill in the Federal Council's first pass, checked against the Procedure steps.                                                                                                                                                                                                                                      |
| 1. Durchgang im Bundesrat abgeschlossen             | `INTRODUCED`      | 3                | Not yet in Parliament.                                                                                                                                                                                                                                                                                                         |
| Einbringung beschlossen                             | `INTRODUCED`      | 1                | The Federal Council decided to introduce its own bill.                                                                                                                                                                                                                                                                         |
| Den Ausschüssen zugewiesen                          | `IN_DELIBERATION` | 7                |                                                                                                                                                                                                                                                                                                                                |
| Überwiesen                                          | `IN_DELIBERATION` | 100              |                                                                                                                                                                                                                                                                                                                                |
| Im Vermittlungsverfahren                            | `IN_DELIBERATION` | 1                |                                                                                                                                                                                                                                                                                                                                |
| Beschlussempfehlung liegt vor                       | `DECISION_READY`  | 10               |                                                                                                                                                                                                                                                                                                                                |
| Verabschiedet                                       | `PASSED`          | 20               | Passed by Parliament; the Federal Council's second pass is still open.                                                                                                                                                                                                                                                         |
| Bundesrat hat zugestimmt                            | `PASSED`          | 2                |                                                                                                                                                                                                                                                                                                                                |
| Bundesrat hat Vermittlungsausschuss nicht angerufen | `PASSED`          | 2                |                                                                                                                                                                                                                                                                                                                                |
| Verkündet                                           | `ENACTED`         | 199              |                                                                                                                                                                                                                                                                                                                                |
| Abgelehnt                                           | `FAILED`          | 32               |                                                                                                                                                                                                                                                                                                                                |
| Für erledigt erklärt                                | `FAILED`          | 7                |                                                                                                                                                                                                                                                                                                                                |
| Einbringung abgelehnt                               | `FAILED`          | 1                | The Federal Council decided not to introduce the bill.                                                                                                                                                                                                                                                                         |
| Bundesrat hat Zustimmung versagt                    | `FAILED`          | 1                | Final unless Parliament or government calls the mediation committee ("Vermittlungsausschuss"), which then changes the DIP status.                                                                                                                                                                                              |
| Erledigt durch Ablauf der Wahlperiode               | `FAILED`          | 0                | Seen in earlier terms.                                                                                                                                                                                                                                                                                                         |
| Zurückgezogen                                       | `FAILED`          | 0                | Seen in earlier terms.                                                                                                                                                                                                                                                                                                         |
| Zusammengeführt mit... (siehe Vorgangsablauf)       | `MERGED`          | 0                | 9 cases in terms 18 and 20, for example a coalition bill merged into the identical government bill, or competing cross-party bills on assisted suicide. The outcome is that of the target Procedure. See "Finding the merge target" below.                                                                                     |
| Abgeschlossen                                       | `FAILED`          | 0                | 2 cases in term 20, both without `verkuendung`. An enacted one is caught by rule 1.                                                                                                                                                                                                                                            |
| Für mit dem Grundgesetz unvereinbar erklärt         | `ENACTED`         | 0                | 1 case in term 20: the second supplementary budget 2021, which the Constitutional Court struck down. It has `verkuendung`, so rule 1 makes it `ENACTED`, which is correct for the legislative process. Whether the law still applies depends on the ruling, so the Procedure gets a court-ruling flag and answers must say so. |

### Finding the merge target

The link isn't in `vorgang_verlinkung`. It is in the `abstract` of the merged Procedure's "2. Beratung" step, as the Printed paper number of the target's Bill:

> Zusammengeführt mit dem Gesetzentwurf der Bundesregierung 18/8829

To resolve it:

1. Take the number after "Zusammengeführt mit" from the step abstract (pattern `\d+/\d+`).
2. Look it up with `/drucksache?f.dokumentnummer=18/8829`. Its `vorgangsbezug` gives the target Procedure ID, here 74545, the enacted Integrationsgesetz.
3. Store the target in `merged_into_id`. The UI shows the target's Legislative state as the outcome.

Checked on 4 of the 9 cases. Two of them are a cycle: the competing assisted-suicide bills of term 20 (Printed papers 20/2293 and 20/2332) were merged into each other, and the vote is recorded under their joint Committee recommendation. If the target is itself `MERGED` back, or the number can't be resolved, we store no target and treat the outcome as unknown, until someone sets the target by hand in the scope rules file (see below).

The step's `mitberaten` field lists all Procedures deliberated together. It isn't enough on its own, because it often lists several.

## Scope rule

### Findings

- The Subject area ("Sachgebiet") "Arbeit und Beschäftigung" alone finds 22 Procedures in term 21 and 51 in term 20. They are all labor law.
- Matching labor-law Descriptors ("Deskriptor") in addition finds 57 in term 21 and 101 in term 20. Most of the extra hits are Omnibus bills that only make small follow-up changes to a labor law, for example the Arbeitsgerichtsgesetz in court digitalization bills, or SGB III in many bills.
- Each Descriptor has a `fundstelle` flag, which marks it as a Central descriptor. With Central descriptors only, they add just 3 Procedures in term 21 and 2 in term 20, for example the BEEG reform and the AGG amendment. Only one is borderline: an EU internal-market emergency law that touches occupational safety.
- The API can't filter on `fundstelle`. But term 21 has only about 460 Gesetzgebung Procedures (5 pages), so fetching all of them and filtering locally is cheaper and simpler than one query per value.

- Rechecked on 2026-12-16: the rule finds 25 Procedures in term 21, 3 of which the scope rules file excludes. The Subject area is less precise than it looked. It also tags laws about professions and benefits, such as the tax adviser exam, the profession of auditors, and highway staff transfers. The Scope rules file's `exclude` list and the Scope classifier handle these.

### Proposed rule

A Procedure is labor law if one of these is true:

- its Subject areas (`sachgebiet`) contain "Arbeit und Beschäftigung", or
- it has a Central descriptor (`fundstelle: true`) whose name is in the list below.

Candidate Descriptor list:

- **Sachbegriffe**: Arbeitsrecht, Arbeitsschutz, Arbeitnehmer, Arbeitgeber, Arbeitsverhältnis, Arbeitsvertrag, Befristetes Arbeitsverhältnis, Arbeitsbedingungen, Arbeitszeit, Mindestlohn, Tarifvertrag, Tarifrecht, Tarifbindung, Leiharbeit, Teilzeitarbeit, Mitbestimmung, Betriebsrat, Arbeitnehmerschutz, Arbeitnehmervertretung, Telearbeit, Elternzeit, Mutterschutz, Urlaub, Betriebliche Altersversorgung, Schwarzarbeit, Illegale Beschäftigung, Kurzarbeitergeld, Geringfügige Beschäftigung, Arbeitsunfall
- **Rechtsmaterialien**: Arbeitszeitgesetz, Mindestlohngesetz, Tarifvertragsgesetz, Kündigungsschutzgesetz, Teilzeit- und Befristungsgesetz, Arbeitnehmerüberlassungsgesetz, Betriebsverfassungsgesetz, Arbeitsschutzgesetz, Arbeitnehmer-Entsendegesetz, Nachweisgesetz, Bundesurlaubsgesetz, Mutterschutzgesetz, Bundeselterngeld- und Elternzeitgesetz, Entgeltfortzahlungsgesetz, Betriebsrentengesetz, Jugendarbeitsschutzgesetz, Allgemeines Gleichbehandlungsgesetz, Heimarbeitsgesetz, Altersteilzeitgesetz, Pflegezeitgesetz, Familienpflegezeitgesetz, Bundestariftreuegesetz, Wissenschaftszeitvertragsgesetz, Entgelttransparenzgesetz

Left out because they add mostly noise: Sozialgesetzbuch III and IV, Arbeitsgerichtsgesetz, Arbeitsmarkt, Arbeitsförderung, Sozialversicherungsbeitrag.

### Scope rules file

The rule's lists live in a file in the repo, not in code or the database. The same file holds the manual fixes:

- Procedures to include or exclude by hand, when the rule or the Scope classifier is wrong. They get `included_by = MANUAL`.
- Merge targets that can't be found automatically.

Changes go through a pull request, so every fix is reviewed and has a history. An admin UI is only worth it once the file grows.

Decided:

- **Omnibus bills** with a real labor article but no labor `fundstelle` are missed by the rule. The Scope classifier handles the Procedures the rule rejects ([ADR 0007](../adr/0007-llm-scope-classifier-and-affected-groups.md)).

- **"Soziale Sicherung"** (20 Procedures in term 21, pensions and benefits) is planned for v1.5, not v1.
