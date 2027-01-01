import { useQuery } from "@tanstack/react-query";
import { fetchHealth } from "./fetch-health.ts";

/** Shows whether the backend is up. Its texts are only in English so far, hence the `lang`. */
export function HealthStatus() {
  const health = useQuery({
    queryKey: ["health"],
    queryFn: ({ signal }) => fetchHealth(signal),
  });

  if (health.isError)
    return (
      <p lang="en" role="alert">
        Backend: unreachable
      </p>
    );

  return (
    <p lang="en" role="status">
      Backend: {health.data?.status ?? "checking…"}
    </p>
  );
}
