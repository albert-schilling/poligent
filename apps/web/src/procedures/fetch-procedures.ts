import { parseJson } from "#/lib/parse-json.ts";
import { postJson } from "#/lib/post-json.ts";
import { getProfile } from "#/profile/profile-store.ts";
import type { ProcedureDetail, ProcedureRequest, ProcedureSummary } from "./procedure.ts";

/** Fetches every Procedure, matched against the stored Profile, the most relevant first. */
export async function fetchProcedures(signal: AbortSignal): Promise<ProcedureSummary[]> {
  const response = await postJson("/api/procedures/matches", createRequest(), signal);

  if (!response.ok) throw new Error(`Loading the Procedures failed: ${response.status}`);

  return parseJson(await response.text()) as ProcedureSummary[];
}

/** Fetches one Procedure, matched against the stored Profile. Returns null when it doesn't exist. */
export async function fetchProcedure(
  id: string,
  signal: AbortSignal,
): Promise<ProcedureDetail | null> {
  const path = `/api/procedures/${encodeURIComponent(id)}/matches`;
  const response = await postJson(path, createRequest(), signal);

  if (response.status === 404) return null;
  if (!response.ok) throw new Error(`Loading the Procedure failed: ${response.status}`);

  return parseJson(await response.text()) as ProcedureDetail;
}

/** Without a Profile, every attribute is unknown. */
function createRequest(): ProcedureRequest {
  return { profile: getProfile() ?? {} };
}
