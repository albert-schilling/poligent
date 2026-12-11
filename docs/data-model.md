# Data model

Status: draft. No code or migration exists yet. Update this file in the same change as any schema change (Flyway migration).

Each backend module owns its tables ([ADR 0005](adr/0005-modular-monolith-with-spring-modulith.md)). No module reads or joins another module's tables. Columns that point to another module's table are plain IDs, not foreign keys. IDs from DIP are kept as they are, so a row can always be traced back to its source.

```mermaid
erDiagram
    procedures ||--o{ procedure_steps : has
    procedures ||--o{ entries_into_force : has
    procedures |o--o| procedures : merged_into
    procedure_steps }o--o| printed_papers : cites
    printed_papers ||--o{ chunks : "split into"
    printed_papers ||--o{ affected_groups : "extracted from"
    procedures ||--o{ affected_groups : has

    procedures {
        text id PK "DIP Procedure ID"
        int electoral_term
        text title
        text abstract
        text dip_status "raw beratungsstand"
        text legislative_state "INTRODUCED ... UNKNOWN"
        text merged_into_id FK "only if MERGED"
        bool consent_required "zustimmungsbeduerftig"
        bool court_ruling "struck down after enactment"
        date promulgated_on
        text promulgation_citation "e.g. BGBl. I 2026 Nr. 225"
        text_array subject_areas
        jsonb descriptors "name, type, central"
        text scope_source "rule or classifier"
        timestamptz dip_updated_at
    }
    procedure_steps {
        text id PK "DIP step ID"
        text procedure_id FK
        text title "e.g. 1. Beratung"
        text chamber "BT or BR"
        date date
        text printed_paper_id FK
        timestamptz first_seen_at "a new row is a Status change"
        timestamptz dip_updated_at
    }
    entries_into_force {
        text procedure_id FK
        date date
        text explanation "which articles"
    }
    printed_papers {
        text id PK "DIP Printed paper ID"
        text document_number "e.g. 21/3207"
        text type "e.g. Gesetzentwurf"
        text chamber "BT or BR"
        date date
        text pdf_url
        bool key_document
        text full_text
    }
    chunks {
        bigint id PK
        text printed_paper_id FK
        text procedure_id FK
        int position
        text text
        vector embedding "pgvector"
        text embedding_model
    }
    affected_groups {
        bigint id PK
        text procedure_id FK
        text printed_paper_id FK
        text group_name "Employment status or Circumstance"
        text effect
        text cited_passage
        text model
        text prompt_version
    }
    sync_state {
        text scope PK "e.g. wp21-gesetzgebung"
        timestamptz high_water_mark
        timestamptz last_run_at
    }
    dip_ids {
        text dip_id PK
        text kind PK "procedure or step"
        text procedure_id
        timestamptz dip_updated_at
    }
    scope_decisions {
        text procedure_id PK "DIP Procedure ID"
        bool labor_law
        text reason
        text input_hash "re-run only if input changes"
        text model
        text prompt_version
        timestamptz decided_at
    }
```

## Tables by module

**`legislation`**: our own model of the legislative data, which the rest of the backend reads.

- `procedures`, `procedure_steps`, `entries_into_force`, `printed_papers`: the tracked Labor-law procedures with their history and documents.
- `chunks`: Key document text split for semantic search, with its embedding.
- `affected_groups`: the LLM-extracted Affected groups ([ADR 0007](adr/0007-llm-scope-classifier-and-affected-groups.md)).

**`ingestion`**: the module's own bookkeeping for talking to DIP. It holds no legislative content, and no other module reads it.

- `sync_state`: where the last sync stopped, so the next one only asks DIP for what changed since then.
- `dip_ids`: every DIP Procedure and step ID in scope, labor law or not. The deletion check compares its row count with DIP's.
- `scope_decisions`: the Scope classifier's decision for each Procedure the rule rejected, so it isn't asked twice for the same input.

**`assessment`**: no tables. Chat is not persisted.
