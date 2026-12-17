-- The full text of a Key document, from the source.
alter table printed_papers add column full_text text;

-- Key document text cut into pieces for semantic search. Derived from full_text, so it can be rebuilt any time.
-- A Printed paper can be cited by several Procedures, so chunks link to the paper, not to a Procedure.
create table chunks (
    id uuid primary key default uuidv7(),

    printed_paper_id uuid not null references printed_papers on delete cascade,
    position int not null,
    text text not null,

    embedding vector(1024) not null,
    embedding_model text not null,

    unique (printed_paper_id, position)
);

-- No vector index yet: an exact scan over a few thousand chunks is fast, and an approximate index can drop
-- results when a query also filters.
