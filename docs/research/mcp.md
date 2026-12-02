# Does an MCP server make sense for Poligent?

Status: first evaluation, written from general knowledge without research. Check the current MCP spec revision and Spring AI's MCP support before deciding.

## What it would be

MCP would be a second adapter next to REST. Its tools would call the same use cases as the REST endpoints. Read-only tools only:

- `search_procedures(query, legislative_state?)`: finds labor-law Procedures.
- `get_procedure(id)`: returns a Procedure's Legislative state, steps and Entry into force dates.
- `assess_relevance(procedure_id, profile)`: returns our Verdict, reasoning, citations and disclaimer.

## For

- **The target role values it.** The architecture of the job I applied to treats MCP as an adapter equal to REST.
- **It is cheap.** Spring AI has an MCP server starter. With Spring Modulith, the tools are a thin layer over `legislation` and `assessment`.
- **One definition, two users.** Our own chat agent can call the same tools.
- **It is easy to demo.** Any MCP client, such as Claude Desktop or the MCP Inspector, can query Poligent.

## Against

- **The client's model writes the final answer.** Our disclaimers and citation rules only hold if `assess_relevance` returns them inside its result. Even then, the client may rephrase or leave them out.
- **There are no accounts.** The server could only run on localhost, which is fine for a local-first project.
- **It is extra surface to test.** Tool schemas need versioning and tests, just like an API.

## First recommendation

Worth doing, but after v1. Build it once the chat works end to end, with the three read-only tools above, served over Streamable HTTP on localhost. Do not add tools that write data, or a raw SQL tool.
