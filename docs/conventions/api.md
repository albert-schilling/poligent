# API

The backend and the web app exchange data over an HTTP API.

## Rules

- One side is the source of truth for every type sent between server and clients, and the other side's types are generated from it. Nobody writes API types by hand on both sides. Here the source is the backend's OpenAPI spec (see [kotlin-spring](kotlin-spring.md)).
- **Temporary exception:** while the backend lacks an endpoint, the web app writes its types by hand, in one module per feature (`procedures/procedure.ts`, `chat/chat-answer.ts`). The app and its simulation ([web](web.md#simulated-api)) share them, so a mismatch fails the type check. The generated types replace each module once the endpoint exists.
- A streamed answer has an explicit `end` event. Without it, the answer was cut off and is an error.
- JSON fields are camelCase. IDs are strings, since JSON numbers lose precision above 2^53.
- Enum values are the same `UPPER_SNAKE` strings in code, JSON and the database.
