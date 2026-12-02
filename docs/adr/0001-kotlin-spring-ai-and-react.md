# Kotlin + Spring Boot + Spring AI backend and React + TanStack Router frontend

The backend uses Kotlin with Spring Boot and Spring AI, and the frontend uses React with TanStack Router. This stack matches the architecture of a job the project is aimed at, and Spring has a large ecosystem with many ready-made building blocks. Spring AI provides structured output, tool calling and a provider-neutral model interface, which avoids vendor lock-in.

## Considered Options

- **LangChain4j on Spring.** Possible, but Spring AI is the native choice and fits Spring's observability out of the box.

## Consequences

- The backend publishes an OpenAPI spec (springdoc-openapi), and the frontend generates its typed client from it. Chat responses stream over SSE.
- Spring AI reports model calls as Micrometer observations, which are exported over OpenTelemetry (see [ADR 0006](0006-grafana-observability-stack.md)).
