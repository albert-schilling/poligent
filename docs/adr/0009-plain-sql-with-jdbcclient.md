# Plain SQL with Spring's JdbcClient

The backend reads and writes Postgres with Spring's `JdbcClient`: plain SQL with named parameters, mapped to Kotlin data classes by hand. Flyway migrations stay the only definition of the schema. Writes from a source are upserts (`insert ... on conflict (source, source_id) do update ... returning id`), so saving the same record twice is safe. Vector search (ADR 0003) is plain SQL too.

## Considered Options

- **Spring Data JDBC.** Repositories without SQL for simple cases. Rejected because saving an aggregate deletes and re-inserts its children, which would lose `first_ingested_at` on Procedure steps, and it decides between insert and update by `id == null`, which doesn't fit upserts by `(source, source_id)`.
- **JPA with Hibernate.** Too much machinery (sessions, dirty checking, lazy loading) for a few tables written by one sync job.
- **jOOQ.** Type-safe SQL, but it needs a code generation step from the schema and has no built-in pgvector type.
- **Exposed.** Kotlin-native and the strongest alternative: version 1.0 shipped in January 2026 with a Spring Boot 4 starter. Rejected for now because its table objects repeat the schema that Flyway already defines.

## Consequences

- SQL typos and wrong column mappings only show up in tests, so every repository is tested against a real Postgres (Testcontainers), directly or through its service.
- Revisit Exposed when row mapping or SQL typos cost real time.
