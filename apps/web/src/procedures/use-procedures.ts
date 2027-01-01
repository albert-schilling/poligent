import { queryOptions, useQuery } from "@tanstack/react-query";
import { useProfileRevision } from "#/profile/use-profile.ts";
import { fetchProcedure, fetchProcedures } from "./fetch-procedures.ts";

/**
 * The query for the Procedure list. The key holds the Profile's revision instead of the Profile,
 * because keys show up in devtools and error messages.
 */
export function proceduresOptions(profileRevision: string) {
  return queryOptions({
    queryKey: ["procedures", "list", profileRevision],
    queryFn: ({ signal }) => fetchProcedures(signal),
  });
}

/** The query for one Procedure. Its data is null when the Procedure doesn't exist. */
export function procedureOptions(id: string, profileRevision: string) {
  return queryOptions({
    queryKey: ["procedures", "detail", id, profileRevision],
    queryFn: ({ signal }) => fetchProcedure(id, signal),
  });
}

/** Every Procedure, matched against the Profile. Loads again when the Profile changes. */
export function useProcedures() {
  return useQuery(proceduresOptions(useProfileRevision()));
}

/** One Procedure, matched against the Profile. Loads again when the Profile changes. */
export function useProcedure(id: string) {
  return useQuery(procedureOptions(id, useProfileRevision()));
}
