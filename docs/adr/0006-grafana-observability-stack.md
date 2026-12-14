# Grafana stack for observability, not Langfuse

All telemetry goes into one self-hosted Grafana stack, so metrics, traces and logs can be viewed and linked in one place.

- **The backend** sends metrics, traces and logs over a single OTLP connection to an OpenTelemetry Collector. Micrometer gives every request one trace ID, and that ID also appears in the logs.
- **The Collector** passes metrics to Prometheus, traces to Tempo and logs to Loki.
- **Grafana** shows all three. A latency spike links to its trace through exemplars, and a span links to the logs written during it.
- **The frontend** uses the OpenTelemetry JS web SDK and sends traces and error logs to the Collector's OTLP HTTP endpoint, with CORS allowed for the frontend. Its API calls carry a `traceparent` header, so a single trace runs from the click in the browser to the LLM call. Before any public deployment, this endpoint needs rate limiting.
- **Spring AI's model calls** appear as spans in Tempo. Prompt and completion text are off by default in Spring AI, so we turn them on explicitly. Prompts contain the Profile and the user's question, which is acceptable only because traces stay on the local machine ([ADR 0004](0004-local-first-except-llm.md)). Before any public deployment, prompt and completion text must be turned off or the Profile removed from them.
- **Eval runs** write a report file and also send their scores as metrics, so a Grafana dashboard tracks quality across runs.

## Considered Options

- **Langfuse.** Its LLM views, datasets and prompt management are better, but it is a separate tool that cannot link to metrics or logs, and it needs about six more containers.
- **Both Langfuse and Grafana.** Rejected because it means two places to look for one request.
- **An agent (Promtail or Alloy) that reads container log files for Loki.** Rejected because sending logs over OTLP keeps one pipeline and puts trace IDs into structured fields. As a result, Loki only receives logs from the backend and frontend, not from Postgres or other containers.
- **Grafana Faro for the frontend.** It gives more, such as Web Vitals and sessions, but it adds a receiver. It is the upgrade path if frontend monitoring becomes a focus.
