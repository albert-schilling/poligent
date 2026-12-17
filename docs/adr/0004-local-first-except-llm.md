# Everything runs locally except the LLM calls

Changed by [ADR 0011](0011-local-embeddings.md): embeddings were an outside call too, and now run locally.

Every part of the system runs in local Docker containers: Postgres, the backend, the frontend and the observability stack ([ADR 0006](0006-grafana-observability-stack.md)). Apart from the public DIP API, which is the data source, the only outside service is the LLM and embedding API. We send no telemetry to a cloud service, because traces and logs contain the questions and Profiles users submit, and that data stays on the machine.
