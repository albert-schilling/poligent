# DIP data model

How the DIP API describes a Procedure, based on spec v1.5 and a live sample from 2026-12-09. Glossary terms are in bold the first time they appear.

## Entities

```mermaid
erDiagram
    VORGANG ||--o{ VORGANGSPOSITION : "has steps (vorgang_id)"
    VORGANG }o--o{ VORGANG : "vorgang_verlinkung"
    VORGANGSPOSITION ||--o| DRUCKSACHE : "fundstelle, if dokumentart = Drucksache"
    VORGANGSPOSITION ||--o| PLENARPROTOKOLL : "fundstelle, if dokumentart = Plenarprotokoll"
    DRUCKSACHE }o--o{ VORGANG : vorgangsbezug
    DRUCKSACHE ||--o| DRUCKSACHE_TEXT : "same id, full text"
    PLENARPROTOKOLL ||--o| PLENARPROTOKOLL_TEXT : "same id, full text"
    AKTIVITAET }o--|| PERSON : person_id
    AKTIVITAET }o--o{ VORGANGSPOSITION : vorgangsbezug

    VORGANG {
        string id PK
        string vorgangstyp "e.g. Gesetzgebung"
        int wahlperiode
        string titel
        string abstract "missing for about 18 percent"
        string beratungsstand "DIP status, free text"
        string_list initiative "who introduced it"
        string_list sachgebiet
        list deskriptor "name, typ, fundstelle flag"
        string_list zustimmungsbeduerftigkeit
        list verkuendung "promulgation, if enacted"
        list inkrafttreten "datum and erlaeuterung, can be several"
        datetime aktualisiert
    }
    VORGANGSPOSITION {
        string id PK
        string vorgang_id FK
        string vorgangsposition "e.g. 1. Beratung, 2. Durchgang"
        string zuordnung "BT, BR, BV or EK"
        string dokumentart "Drucksache or Plenarprotokoll"
        date datum
        object fundstelle "id, dokumentnummer, pdf_url, seite"
        list ueberweisung "committee referrals"
        list beschlussfassung "decisions and votes"
        list urheber
        datetime aktualisiert
    }
    DRUCKSACHE {
        string id PK
        string dokumentnummer "e.g. 21/3207 or 553/25"
        string drucksachetyp "e.g. Gesetzentwurf"
        string herausgeber "BT or BR"
        date datum
        string pdf_hash
    }
    DRUCKSACHE_TEXT {
        string id PK
        string text
    }
    PLENARPROTOKOLL {
        string id PK
        string dokumentnummer "e.g. 21/50"
        string herausgeber "BT or BR"
        date datum
    }
    PLENARPROTOKOLL_TEXT {
        string id PK
        string text
    }
    AKTIVITAET {
        string id PK
        string aktivitaetsart "e.g. Rede"
        string person_id FK
    }
    PERSON {
        string id PK
        string nachname
        string fraktion
    }
```

What matters for Poligent:

- **Procedure** (`Vorgang`) carries the DIP status, the topic tags, the promulgation and the Entry into force dates.
- **Procedure step** (`Vorgangsposition`) is the history. `zuordnung` says which chamber the step belongs to.
- **Printed paper** (`Drucksache`) is reached through the step's `fundstelle.id`. Its full text comes from `/drucksache-text` with the same ID.
- `Plenarprotokoll`, `Aktivitaet` and `Person` (plenary minutes, speeches, members) are out of scope for v1.

## A Procedure's path through Bundestag and Bundesrat

Real example: "Gesetz zur Beschleunigung der Anerkennungsverfahren ausländischer Berufsqualifikationen in Heilberufen", a government bill.

```mermaid
flowchart LR
    subgraph BR1 [Bundesrat, first pass]
        a["Gesetzentwurf<br/>Drs 553/25<br/>2025-10-10"] --> b["1. Durchgang<br/>2025-11-21"]
    end
    subgraph BT [Bundestag]
        c["Gesetzentwurf<br/>Drs 21/3207<br/>2025-12-10"] --> d["1. Beratung<br/>2025-12-18"]
        d --> e["Beschlussempfehlung<br/>Drs 21/4990<br/>2026-03-25"]
        e --> f["2. and 3. Beratung<br/>2026-03-26"]
    end
    subgraph BR2 [Bundesrat, second pass]
        g["Gesetzesbeschluss<br/>Drs 207/26<br/>2026-04-17"] --> h["2. Durchgang<br/>2026-05-08"]
    end
    b --> c
    f --> g
    h --> i["Verkündung<br/>BGBl. I 2026 Nr. 225<br/>2026-07-28"]
    i --> j["Inkrafttreten<br/>2026-07-29 for some articles<br/>2026-11-01 for the rest"]
```

How our Legislative states map onto it:

| Path                                                                | Legislative state |
| ------------------------------------------------------------------- | ----------------- |
| Bundesrat first pass, then Bundestag before committee referral      | `INTRODUCED`      |
| Bundestag committees                                                | `IN_DELIBERATION` |
| Committee recommendation published                                  | `DECISION_READY`  |
| Bundestag passed it, Bundesrat second pass and promulgation pending | `PASSED`          |
| Promulgated                                                         | `ENACTED`         |

Notes:

- Only government bills start in the Bundesrat. Bills from the Bundestag's parliamentary groups start directly in the Bundestag. Bills from the Bundesrat start there, and the Bundestag only receives them after the Bundesrat decides to introduce them.
- The same bill has a different Printed paper number in each chamber: 553/25 in the Bundesrat and 21/3207 in the Bundestag.
- One law can enter into force on several dates, per article.
