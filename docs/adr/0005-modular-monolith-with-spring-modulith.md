# Modular monolith with Spring Modulith

The backend is a single deployable divided into modules, and Spring Modulith enforces their boundaries. Each module is a package with a public API. Modules talk to each other through that API or through events, and `ApplicationModules.verify()` runs in CI. We get clear boundaries without the cost of running several services, and parts like ingestion can still be split out later.

Modules:

- **ingestion**: the DIP client and the scheduled sync. It hands DIP data to `legislation` through that module's public API.
- **legislation**: owns Procedures, Procedure steps, Printed papers, the Legislative state mapping, the chunks and their embeddings, and search. It publishes an event for each Status change.
- **assessment**: the chat and the Relevance assessment. It reads only through `legislation`'s search API.

## Considered Options

- **A separate `retrieval` module that owns the chunks.** Rejected. Modules may not join each other's tables, and the combined structured and semantic query from [ADR 0003](0003-postgres-pgvector-single-store.md) needs chunks and Procedures in the same module.
