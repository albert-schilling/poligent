# Data model

Status: draft. `V2__create_legislation_tables.sql` creates `procedures` (without `merged_into_id`), `procedure_steps`, `printed_papers`, `entries_into_force` and `chunks`. `V3__create_matching_tables.sql` creates `profile_attributes`, `affected_groups`, `affected_group_criteria` and `procedure_effects`. The other tables and columns are planned. Update this file in the same change as any schema change (Flyway migration).

Each backend module owns its tables ([ADR 0005](adr/0005-modular-monolith-with-spring-modulith.md)). By default, no module reads or joins another module's tables, and there are no foreign keys between them. Exceptions need an ADR. Naming, IDs, value sets and constraints follow [conventions](conventions/postgres.md).

## In short

- **One store.** One Postgres database holds the relational data and, with pgvector, the embeddings ([ADR 0003](adr/0003-postgres-pgvector-single-store.md)).
- **Normalized tables, owned by modules.** A Procedure has steps, printed papers and their chunks. Subject areas and descriptors are lookup tables with link tables. `ingestion` keeps the sync state and cached scope decisions, and `legislation` keeps the cleaned-up data.
- **Ready for more sources.** Every record keeps its `source` and `source_id` next to our own UUIDv7 `id` ([conventions](conventions/postgres.md)).
- **Matching is data, not LLM calls per user.** An LLM extracts Effects once per Key document. Each Effect points to an Affected group: Criteria over Profile attributes, stored once per distinct group. Matching a Profile is then a check in code ([ADR 0008](adr/0008-normalized-affected-groups.md)).
- **EAV-style criteria.** `affected_group_criteria` stores rows of attribute, operator and value (entity-attribute-value), with the attributes listed in `profile_attributes`. A new attribute is one row added by a data migration plus Kotlin code, not a new column. The cost: `value` is text, so the code checks it against the attribute's type, not the database.
- **No personal data.** The Profile stays in the browser and is never stored ([conventions](conventions/project.md)).

## Diagram

```mermaid
erDiagram
    procedures ||--o{ procedure_steps : has
    procedures ||--o{ entries_into_force : has
    procedures |o--o| procedures : merged_into
    procedures ||--o{ procedure_subject_areas : has
    subject_areas ||--o{ procedure_subject_areas : tags
    procedures ||--o{ procedure_descriptors : has
    descriptors ||--o{ procedure_descriptors : tags
    procedure_steps }o--o| printed_papers : cites
    printed_papers ||--o{ chunks : "split into"
    procedures ||--o{ procedure_effects : has
    printed_papers ||--o{ procedure_effects : "extracted from"
    affected_groups ||--o{ procedure_effects : "affected by"
    affected_groups ||--|{ affected_group_criteria : combines
    profile_attributes ||--o{ affected_group_criteria : "checked by"
    profile_attributes |o--o{ profile_attributes : depends_on

    procedures {
        uuid id PK
        text source
        text source_id
        text source_status
        timestamptz source_updated_at
        int electoral_term
        text title
        text abstract
        text_array initiators
        text legislative_state
        uuid merged_into_id FK
        bool requires_consent
        date promulgated_on
        text promulgation_citation
        bool is_struck_down
        text included_by "RULE, CLASSIFIER or MANUAL"
    }
    subject_areas {
        uuid id PK
        text source
        text name
        text label_en
    }
    procedure_subject_areas {
        uuid procedure_id PK
        uuid subject_area_id PK
    }
    descriptors {
        uuid id PK
        text source
        text name
        text type "CONCEPT, LAW, ..."
    }
    procedure_descriptors {
        uuid procedure_id PK
        uuid descriptor_id PK
        bool is_central
    }
    procedure_steps {
        uuid id PK
        text source
        text source_id
        timestamptz source_updated_at
        timestamptz first_ingested_at
        uuid procedure_id FK
        text title
        text chamber
        date occurred_on
        uuid printed_paper_id FK
    }
    entries_into_force {
        uuid id PK
        uuid procedure_id FK
        date applies_from
        text explanation
    }
    printed_papers {
        uuid id PK
        text source
        text source_id
        text source_type
        text document_type
        text document_number
        text chamber
        date published_on
        text pdf_url
        bool is_key_document
        text full_text
        timestamptz effects_extracted_at
    }
    chunks {
        uuid id PK
        uuid printed_paper_id FK
        int position
        text heading_path
        text text
        vector embedding
        text embedding_model
        tsvector search_vector
    }
    profile_attributes {
        uuid id PK
        text name UK
        text category "BASE, WORK, EDUCATION, FAMILY"
        text type "ENUM, ENUM_SET, BOOLEAN, NUMBER"
        uuid depends_on_id FK
    }
    affected_groups {
        uuid id PK
        text criteria_key UK
    }
    affected_group_criteria {
        uuid affected_group_id PK
        uuid profile_attribute_id PK
        bool is_age PK
        text operator PK
        text value PK
    }
    procedure_effects {
        uuid id PK
        uuid procedure_id FK
        uuid printed_paper_id FK
        uuid affected_group_id FK
        text addressee_quote
        text effect
        text impact_level
        bool is_fully_mapped
        text cited_passage
        text model
        text prompt_version
        text attributes_version
    }
    sync_state {
        text source PK
        text scope PK
        timestamptz high_water_mark
        timestamptz last_run_at
    }
    source_records {
        text source PK
        text kind PK
        text source_id PK
        text parent_source_id
        timestamptz source_updated_at
    }
    scope_decisions {
        text source PK
        text source_id PK
        bool is_in_scope
        text reason
        text input_hash
        text model
        text prompt_version
        timestamptz decided_at
    }
```

## `legislation` module

Our own model of the legislative data, the same for every source. The rest of the backend reads it.

### `procedures`

One tracked Labor-law procedure.

| Column                  | Meaning                                                                                                                                                                                 |
| ----------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `id`                    | Our ID.                                                                                                                                                                                 |
| `source`, `source_id`   | Where it comes from, for example `DIP` and the DIP Procedure ID.                                                                                                                        |
| `source_status`         | The source's status, stored raw. For DIP the DIP status ("Beratungsstand"). Input for `legislative_state`.                                                                              |
| `source_updated_at`     | When the source last changed the record.                                                                                                                                                |
| `electoral_term`        | Electoral term, for example 21.                                                                                                                                                         |
| `title`, `abstract`     | The source's title and summary, in German.                                                                                                                                              |
| `initiators`            | Who introduced the bill, as the source names them, for example "Bundesregierung" (Initiators).                                                                                          |
| `legislative_state`     | Our Legislative state, mapped from `source_status` and `promulgated_on`.                                                                                                                |
| `merged_into_id`        | The Procedure this one was merged into, found automatically or set by hand in the scope rules file.                                                                                     |
| `requires_consent`      | The law needs the Federal Council's consent ("zustimmungsbedürftig"), so the Federal Council can still stop it after Parliament passed it. Empty for sources without a Federal Council. |
| `promulgated_on`        | Date the law was published in the Federal Law Gazette.                                                                                                                                  |
| `promulgation_citation` | Where it was published, for example "BGBl. I 2026 Nr. 225".                                                                                                                             |
| `is_struck_down`        | The Federal Constitutional Court declared the law incompatible with the Basic Law after it was enacted.                                                                                 |
| `included_by`           | Why we track it: `RULE` (source tags matched), `CLASSIFIER` (only the Scope classifier included it) or `MANUAL` (scope rules file). The UI marks the last two.                          |

Constraints:

- unique `(source, source_id)`
- `merged_into_id` references `procedures`, and is only set if `legislative_state = 'MERGED'`
- `promulgated_on` is set if and only if `legislative_state = 'ENACTED'`
- `is_struck_down` is only true if `legislative_state = 'ENACTED'`
- `source`, `legislative_state` and `included_by` only take the listed values

### `subject_areas` and `procedure_subject_areas`

A source's broad topics, such as DIP's Subject areas, and which Procedure has which. About 30 rows for DIP. Each source keeps its own list; we don't map them onto a shared one.

| Column           | Meaning                                                                                    |
| ---------------- | ------------------------------------------------------------------------------------------ |
| `id`             | Our ID.                                                                                    |
| `source`, `name` | The source and its original name, for example "Arbeit und Beschäftigung". Unique together. |
| `label_en`       | English label for the UI, curated in the migration.                                        |

### `descriptors` and `procedure_descriptors`

The source's controlled keywords, such as DIP's Descriptors, and which Procedure has which. DIP gives Descriptors no ID, so `(source, name, type)` is unique.

| Column           | Meaning                                                                                                                                                                                                                 |
| ---------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `id`             | Our ID.                                                                                                                                                                                                                 |
| `source`, `name` | The source and the original keyword, for example "Mindestlohn".                                                                                                                                                         |
| `type`           | Our mapping of the source's type: `CONCEPT` (DIP: "Sachbegriffe"), `LAW` ("Rechtsmaterialien"), `INSTITUTION` ("Institutionen"), `PLACE` ("Geograph. Begriffe"), `PERSON` ("Personen") or `FREE` ("Freier Deskriptor"). |
| `is_central`     | On the link table: it is a Central descriptor of this Procedure (DIP: `fundstelle: true`).                                                                                                                              |

Which Descriptors count as labor-related is not stored here. That belongs to the scope rule in `ingestion`.

### `procedure_steps`

One Procedure step. A new row is a Status change.

| Column                | Meaning                                                                                                                                                                                                                 |
| --------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `id`                  | Our ID.                                                                                                                                                                                                                 |
| `source`, `source_id` | Source and the source's step ID. Unique together.                                                                                                                                                                       |
| `source_updated_at`   | When the source last changed the record. A new value on a known step is a silent correction, not a Status change.                                                                                                       |
| `first_ingested_at`   | When `ingestion` first stored the step. Written once, never updated. DIP often adds a step days after `occurred_on`, so this, not `occurred_on`, decides what is new for the user and when a Status change event fires. |
| `procedure_id`        | The Procedure it belongs to.                                                                                                                                                                                            |
| `title`               | The kind of step, for example "1. Beratung" (first reading).                                                                                                                                                            |
| `chamber`             | The Chamber: `PARLIAMENT` or `FEDERAL_COUNCIL` (DIP: `BT`, `BR`).                                                                                                                                                       |
| `occurred_on`         | The day the step happened in parliament.                                                                                                                                                                                |
| `printed_paper_id`    | The Printed paper the step refers to. A DIP step refers to exactly one document ("fundstelle"); this is empty if that document is a plenary protocol, which we don't store.                                             |

A step the source moves to another Procedure keeps its `first_ingested_at`, so it doesn't count as new there. Steps and Printed papers the source deletes stay until `ingestion` checks for deletions.

Constraints: unique `(source, source_id)`; `procedure_id` and `printed_paper_id` are foreign keys, and deleting a Procedure deletes its steps; `source` and `chamber` only take the listed values.

### `entries_into_force`

When an enacted law starts to apply. One law can have several dates, for example most articles the day after promulgation and one article months later.

| Column         | Meaning                                                           |
| -------------- | ----------------------------------------------------------------- |
| `id`           | Our ID.                                                           |
| `procedure_id` | The enacted Procedure.                                            |
| `applies_from` | The day these parts start to apply.                               |
| `explanation`  | Which parts, as the source states it, for example "Art. 1 bis 3". |

Saving a Procedure replaces all its rows here, since a source only lists the current dates, so `procedure_id` has an index. Deleting a Procedure deletes them.

### `printed_papers`

A Printed paper linked from a Procedure step: bills, committee recommendations, Federal Council decisions and so on.

| Column                 | Meaning                                                                                                                                                                                                                                                                    |
| ---------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `id`                   | Our ID.                                                                                                                                                                                                                                                                    |
| `source`, `source_id`  | Source and the source's document ID. Unique together.                                                                                                                                                                                                                      |
| `source_type`          | The source's document type, stored raw, for example "Gesetzentwurf".                                                                                                                                                                                                       |
| `document_type`        | Our type, mapped from `source_type`: `BILL`, `COMMITTEE_RECOMMENDATION`, `AMENDMENT`, `STATEMENT`, `DECISION` or `OTHER`. The UI shows papers by this type.                                                                                                                |
| `document_number`      | The official number, for example "21/3207" (Parliament) or "553/25" (Federal Council).                                                                                                                                                                                     |
| `chamber`              | Chamber that published it.                                                                                                                                                                                                                                                 |
| `published_on`         | Publication date printed on the paper.                                                                                                                                                                                                                                     |
| `pdf_url`              | Link to the official PDF.                                                                                                                                                                                                                                                  |
| `is_key_document`      | We analyse its full text: it is Parliament's Bill or Committee recommendation. Other papers are only listed with their link.                                                                                                                                               |
| `full_text`            | The full text from the source, only for Key documents. For DIP, its text endpoint, which already joins words that the PDF hyphenates at line ends. It is the source for `chunks` and Effect extraction, and the reference for checking that cited passages exist verbatim. |
| `effects_extracted_at` | When the Effects were extracted from `full_text`. Empty until then, and again when `full_text` changes, no Procedure cites the document anymore or it is no longer a Key document. A Key document can have no Effects, so missing rows in `procedure_effects` don't tell.  |

A Printed paper isn't tied to one Procedure: it is linked through steps, and one paper can be cited by steps of several Procedures.

`full_text` is fetched once: the backfill only fetches papers that have no text yet. If the source later corrects a text, we keep the old one and its chunks. The daily sync will need to fetch changed texts again. A first idea: store DIP's `pdf_hash` next to `full_text`. The sync asks `/drucksache-text` for texts changed since its last run (`f.aktualisiert.start`), and re-fetches and re-embeds only Key documents whose hash changed. Comparing the hash skips updates that only touch metadata.

Constraints: unique `(source, source_id)`; `source`, `document_type` and `chamber` only take the listed values.

### `chunks`

Key document text cut into pieces of a few hundred words for search. They are derived from `full_text` and can be rebuilt at any time.

| Column             | Meaning                                                                                                                                                |
| ------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `id`               | Our ID.                                                                                                                                                |
| `printed_paper_id` | The Key document the chunk comes from.                                                                                                                 |
| `position`         | Order within the paper. Unique per paper.                                                                                                              |
| `heading_path`     | The headings above the chunk, outermost first: `Begründung › B. Besonderer Teil › Zu Artikel 1`. Empty for a text cut by word count.                   |
| `text`             | The chunk's text.                                                                                                                                      |
| `embedding`        | Its vector (pgvector), for similarity search.                                                                                                          |
| `embedding_model`  | The model that produced the vector, as the model reports it. A search only compares vectors of the same model. Chunks are re-embedded when it changes. |
| `search_vector`    | The words of `heading_path` and `text`, stemmed with Postgres's German configuration, for keyword search. Generated by Postgres.                       |

Chunks follow the headings of the Key document: its parts (such as Vorblatt, Gesetzestext, Begründung, Anlagen, and in Committee recommendations Beschlussempfehlung and Bericht), A., I., Artikel, § and "Zu Artikel", "Zu Nummer" and so on. Small neighbouring sections under the same heading are merged, up to 300 words. Longer sections are split at numbered paragraphs, then at sentences, without overlap. A piece that starts inside a list repeats the sentence that leads into it. The embedding is made from the heading path and the text together. A text without known headings is cut into overlapping pieces of 300 words instead. Run `./gradlew :api:chunkReport` to read how the dev database's Key documents are cut ([eval/README.md](../eval/README.md#chunk-report)). A Printed paper can be cited by several Procedures, so a chunk links to its paper, and a search finds the Procedures through `procedure_steps`. The embedding comes from `snowflake-arctic-embed2` in Ollama and has 1024 dimensions ([ADR 0011](adr/0011-local-embeddings.md)).

Search fuses two rankings: by meaning (the embedding) and by keywords (`search_vector`), where the keywords are the legal terms for everyday words in the question ([ADR 0013](adr/0013-hybrid-search-in-postgres.md)).

Constraints: unique `(printed_paper_id, position)`; deleting a Printed paper deletes its chunks. A GIN index on `search_vector` serves keyword search. No vector index yet: an exact scan over a few thousand chunks is fast, and an approximate index can drop results when a query also filters.

### Matching tables

Whom a Procedure affects, and how ([ADR 0008](adr/0008-normalized-affected-groups.md)). An Affected group only says _who_, as a set of Criteria, and is shared by every Procedure that addresses it. An Effect says _how_ one Procedure affects one group. Groups are derived data: when the attribute list changes in meaning, the affected Key documents are extracted again.

#### `profile_attributes`

The kinds of facts a Profile can hold. Filled by a Flyway migration. In Kotlin, the list is `Profile` flattened: each property of its nested classes is one attribute. At startup, the backend checks the table against that list and refuses to start if they differ. Allowed values of `ENUM` and `ENUM_SET` attributes are checked in Kotlin.

| Column          | Meaning                                                                                                                                                        |
| --------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `id`            | Our ID.                                                                                                                                                        |
| `name`          | For example `employment` or `company_size`. Unique.                                                                                                            |
| `type`          | `ENUM` (pick one), `ENUM_SET` (pick several), `BOOLEAN` (yes or no) or `NUMBER` (a number, or a range in the Profile).                                         |
| `category`      | The nested class of `Profile` that holds it: `BASE`, `WORK`, `EDUCATION` or `FAMILY`. The form groups its fields by it.                                        |
| `depends_on_id` | The attribute that needs a value before this one makes sense, for example `employment` for `company_size`. The form hides the field until then. Usually empty. |

`age` is not an attribute of its own: the Profile stores `birth_year`, and matching derives the age on the day it runs. Criteria can use either, for example `age LTE 17` or `birth_year LTE 1963`. A Criterion on the age points to `birth_year` and has `is_age` set.

The backend serves the attribute list (types, allowed values, labels) through the API. The frontend builds the Profile form from it, and the backend rejects Profiles that don't fit it.

#### `affected_groups` and `affected_group_criteria`

An Affected group is a unique set of Criteria, joined by AND. Each row of the link table is one Criterion of the group. Groups never change: different criteria make a different group.

| Column                         | Meaning                                                                                                                                                                                                                                                                                                                       |
| ------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `affected_groups.id`           | Our ID.                                                                                                                                                                                                                                                                                                                       |
| `affected_groups.criteria_key` | The group's criteria as one canonical text: each `profile_attribute_id operator value`, with `age` after the ID if `is_age` is set, sorted and joined. Unique, so each set exists once. A database can't enforce uniqueness of a set of rows in a link table, so this key does it. Written once, together with the link rows. |
| `profile_attribute_id`         | The attribute the Criterion checks. An attribute in use can't be deleted.                                                                                                                                                                                                                                                     |
| `is_age`                       | The Criterion compares the age derived from `birth_year` instead of the year itself.                                                                                                                                                                                                                                          |
| `operator`                     | `EQ`, `NEQ` (for `ENUM`, `BOOLEAN`, `NUMBER`), `CONTAINS`, `NOT_CONTAINS` (for `ENUM_SET`), `GT`, `GTE`, `LT`, `LTE` (for `NUMBER`).                                                                                                                                                                                          |
| `value`                        | The value to compare with, in canonical text form, for example `EMPLOYER`, `true` or `50`.                                                                                                                                                                                                                                    |

A group can have two Criteria on the same attribute, for example `company_size GTE 11` and `company_size LTE 49`. Criteria that mean the same are stored the same way, so they give one group: `NEQ true` becomes `EQ false`, and as all numbers are whole, `GT 10` becomes `GTE 11` and `LT 50` becomes `LTE 49`. Groups that no Effect points to anymore are deleted. Renaming an allowed value means one `UPDATE` on `value` plus recomputing the affected keys, in the same migration.

#### `procedure_effects`

How one Procedure affects one Affected group, extracted by the LLM from one Key document ([ADR 0007](adr/0007-llm-scope-classifier-and-affected-groups.md)). A Procedure can have several Effects, also several on the same group.

| Column                    | Meaning                                                                                                                                                                                                                                                                                       |
| ------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `id`                      | Our ID.                                                                                                                                                                                                                                                                                       |
| `procedure_id`            | The Procedure.                                                                                                                                                                                                                                                                                |
| `printed_paper_id`        | The Key document it was extracted from.                                                                                                                                                                                                                                                       |
| `affected_group_id`       | Whom it affects.                                                                                                                                                                                                                                                                              |
| `addressee_quote`         | Whom the law addresses, quoted verbatim from the Key document, for example "Arbeitnehmerinnen und Arbeitnehmer". The whole sentence if the LLM's words aren't verbatim in it.                                                                                                                 |
| `effect`                  | How the Procedure affects them, in one or two sentences.                                                                                                                                                                                                                                      |
| `impact_level`            | Impact level: `HIGH`, `MEDIUM` or `LOW`.                                                                                                                                                                                                                                                      |
| `is_fully_mapped`         | False if the law addresses a narrower group than our attributes can express, for example minimum-wage earners when the Profile has no wage, or if a Criterion lacks one on the attribute it depends on. Then a Profile matches at most `POSSIBLY`.                                            |
| `cited_passage`           | The passage from the Key document that shows the Effect: up to three consecutive sentences. The LLM names them by number and our code copies them, so they are verbatim except for joined line breaks and line-end hyphens. Required.                                                         |
| `model`, `prompt_version` | Which model and prompt produced the row. The version is a hash of the prompt's instructions.                                                                                                                                                                                                  |
| `attributes_version`      | A hash of the attribute list (names, types, dependencies, allowed values) the extraction used, computed from the code. A changed hash tells us the attribute list changed, not the prompt, so only the Effects that use the changed attributes, or are not fully mapped, are extracted again. |

When a Key document is extracted again, its Effects are replaced in one transaction. If the extraction fails, the old ones stay. If the text changed while the LLM read it, nothing is stored and the next run reads the new text. If several Procedures cite the document, each gets its own row per Effect.

A source can change later which Procedure cites which document. So each run first brings the Effects in line, without asking the LLM: a Procedure that now cites an extracted document gets copies of its Effects, and Effects are deleted if their Procedure no longer cites the document or it is no longer a Key document. A document that no Procedure cites anymore, or that is no longer a Key document, counts as not extracted, so it is extracted again if it comes back.

Deleting a Procedure or a Printed paper deletes its Effects. `printed_paper_id` and `affected_group_id` have indexes, because an extraction deletes the document's old Effects and then the groups no Effect points to.

## `ingestion` module

The module's own bookkeeping for talking to sources. It holds no legislative content, and no other module reads it.

Besides these tables, `ingestion` has a **scope rules file** in the repo, `apps/api/src/main/resources/scope-rules.yaml`, with one section per source. For DIP it lists the labor-related Subject areas and Central descriptors of the scope rule, and Procedures to include or exclude by hand. Merge targets that can't be found automatically will follow. Changes go through a pull request.

### `sync_state`

Where the last sync stopped. One row per slice of a source that we sync.

| Column            | Meaning                                                                                                                   |
| ----------------- | ------------------------------------------------------------------------------------------------------------------------- |
| `source`, `scope` | The slice, for example `DIP` and `wp21-gesetzgebung`: all legislative Procedures of term 21.                              |
| `high_water_mark` | The latest change time seen. The next sync asks the source only for records changed since then, minus one day of overlap. |
| `last_run_at`     | When the last sync finished. An alert fires if it gets too old.                                                           |

### `source_records`

`ingestion`'s list of everything that exists in the synced slice of the source: one row per Procedure and per step, labor law or not, with its last change time. It holds no content, only IDs and timestamps. `legislation` only holds the labor-law Procedures, so this is the only complete list. It is used to:

- compare our count with the source's count every day, to notice deletions;
- tell a new step (Status change) from a changed one (correction);
- notice when a Procedure we skipped gets labor-related tags later.

| Column                        | Meaning                                                 |
| ----------------------------- | ------------------------------------------------------- |
| `source`, `kind`, `source_id` | The source, `PROCEDURE` or `STEP`, and the source's ID. |
| `parent_source_id`            | For a step, its Procedure's source ID.                  |
| `source_updated_at`           | When the source last changed the record.                |

### `scope_decisions`

The Scope classifier's decision for each Procedure the scope rule rejected. It stops us from asking the LLM twice about the same input.

| Column                    | Meaning                                                                                                                     |
| ------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| `source`, `source_id`     | The Procedure.                                                                                                              |
| `is_in_scope`             | The decision: does the Procedure belong to the tracked scope (today: labor law)?                                            |
| `reason`                  | The classifier's short reason.                                                                                              |
| `input_hash`              | Hash of the classifier's input (title, abstract, Subject areas, Descriptors). The classifier only runs again if it changes. |
| `model`, `prompt_version` | Which model and prompt decided.                                                                                             |
| `decided_at`              | When.                                                                                                                       |

## `assessment` module

No tables. Chat is not persisted, and the Profile is stored in the browser.
