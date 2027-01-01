import { useQuery } from "@tanstack/react-query";
import { useProfileRevision } from "#/profile/use-profile.ts";
import { fetchProcedure, fetchProcedures } from "./fetch-procedures.ts";

/**
 * Every Procedure, matched against the Profile. Loads again when the Profile changes.
 * The key holds the Profile's revision instead of the Profile, because keys show up in devtools and
 * error messages.
 */
export function useProcedures() {
  return useQuery({
    queryKey: ["procedures", "list", useProfileRevision()],
    queryFn: ({ signal }) => fetchProcedures(signal),
  });
}

/** One Procedure, matched against the Profile, or null when it doesn't exist. */
export function useProcedure(id: string) {
  return useQuery({
    queryKey: ["procedures", "detail", id, useProfileRevision()],
    queryFn: ({ signal }) => fetchProcedure(id, signal),
  });
}
