# Modular monolith

The backend is one deployable, split into modules ([ADR 0005](../adr/0005-modular-monolith-with-spring-modulith.md)). Spring Modulith enforces it (see [kotlin-spring](kotlin-spring.md)).

## Rules

- **Slices, then layers.** Each module is one top-level package for one part of the domain. Inside it, the usual layers: web (controllers), services, repositories.
- **Layer names.** A class's name ends in its layer: `*Controller`, `*Service`, `*Repository`. A controller handles HTTP, a service holds the rules and the transaction, a repository only reads and writes the database. Calls go down only: controllers to services, services to repositories. `LayersTest` enforces this.
- **Public API.** Only types in a module's root package are public: the interfaces and data types other modules call. Everything in sub-packages is internal, and a check in CI enforces it.
- **Own tables.** A module only reads and writes its own tables, with no foreign keys or joins between modules' tables. If a module needs another module's data in a query, first check whether the table belongs in the other module. A deliberate exception needs an ADR.
- HTTP endpoints live in the module that owns the use case, for example the chat in `assessment`.
- **Module diagrams.** A test writes Spring Modulith's `Documenter` diagrams to `docs/modules/`, and they are committed with the change, so the docs show the modules as the code has them.
