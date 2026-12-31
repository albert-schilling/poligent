create table procedures (
    id uuid primary key default uuidv7(),

    source text not null check (source in ('DIP')),
    source_id text not null,
    source_status text,
    source_updated_at timestamptz not null,

    electoral_term int not null,
    title text not null,
    abstract text,
    initiators text[] not null,

    legislative_state text not null check (
        legislative_state in (
            'INTRODUCED', 'IN_DELIBERATION', 'DECISION_READY', 'PASSED', 'ENACTED', 'MERGED', 'FAILED', 'UNKNOWN'
        )
    ),
    requires_consent boolean,
    promulgated_on date,
    promulgation_citation text,
    is_struck_down boolean not null,

    included_by text not null check (included_by in ('RULE', 'CLASSIFIER', 'MANUAL')),

    unique (source, source_id),
    check ((legislative_state = 'ENACTED') = (promulgated_on is not null)),
    check (not is_struck_down or legislative_state = 'ENACTED')
);

create table entries_into_force (
    id uuid primary key default uuidv7(),
    procedure_id uuid not null references procedures on delete cascade,
    applies_from date not null,
    explanation text
);

-- Saving a Procedure replaces its entries into force.
create index on entries_into_force (procedure_id);

create table printed_papers (
    id uuid primary key default uuidv7(),

    source text not null check (source in ('DIP')),
    source_id text not null,
    source_type text,

    document_type text not null check (
        document_type in ('BILL', 'COMMITTEE_RECOMMENDATION', 'AMENDMENT', 'STATEMENT', 'DECISION', 'OTHER')
    ),
    document_number text not null,
    chamber text not null check (chamber in ('PARLIAMENT', 'FEDERAL_COUNCIL')),
    published_on date not null,
    pdf_url text,
    is_key_document boolean not null,
    -- The full text of a Key document, from the source.
    full_text text,
    -- When the Effects were extracted from full_text. A document can have none, so their rows can't tell.
    effects_extracted_at timestamptz,

    unique (source, source_id)
);

create table procedure_steps (
    id uuid primary key default uuidv7(),

    source text not null check (source in ('DIP')),
    source_id text not null,
    source_updated_at timestamptz not null,
    first_ingested_at timestamptz not null default now(),

    procedure_id uuid not null references procedures on delete cascade,
    title text not null,
    chamber text not null check (chamber in ('PARLIAMENT', 'FEDERAL_COUNCIL')),
    occurred_on date not null,
    printed_paper_id uuid references printed_papers,

    unique (source, source_id)
);

-- Key document text cut into pieces for search. Derived from full_text, so it can be rebuilt any time.
-- A Printed paper can be cited by several Procedures, so chunks link to the paper, not to a Procedure.
create table chunks (
    id uuid primary key default uuidv7(),

    printed_paper_id uuid not null references printed_papers on delete cascade,
    position int not null,
    -- The headings above the chunk, outermost first: "Begründung › B. Besonderer Teil". Empty if none.
    heading_path text not null,
    text text not null,

    embedding vector(1024) not null,
    embedding_model text not null,
    -- The words of heading_path and text, stemmed with Postgres's German configuration, for keyword search.
    search_vector tsvector not null generated always as (to_tsvector('german', heading_path || ' ' || text)) stored,

    unique (printed_paper_id, position)
);

-- No vector index yet: an exact scan over a few thousand chunks is fast, and an approximate index can drop
-- results when a query also filters.

-- Serves keyword search.
create index chunks_search_vector_idx on chunks using gin (search_vector);
