# API

The backend and the web app exchange data over an HTTP API.

## Rules

- One side is the source of truth for every type sent between server and clients, and the other side's types are generated from it. Nobody writes API types by hand on both sides. Here the source is the backend's OpenAPI spec (see [kotlin-spring](kotlin-spring.md)).
- JSON fields are camelCase. IDs are strings, since JSON numbers lose precision above 2^53.
- Enum values are the same `UPPER_SNAKE` strings in code, JSON and the database.
