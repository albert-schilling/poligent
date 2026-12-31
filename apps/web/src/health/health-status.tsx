import { useQuery } from "@tanstack/react-query";
import { fetchHealth } from "./fetch-health.ts";

/** Shows whether the backend is up. */
export function HealthStatus() {
  const health = useQuery({
    queryKey: ["health"],
    queryFn: ({ signal }) => fetchHealth(signal),
  });

  if (health.isError) return <p role="alert">Backend: unreachable</p>;

  return (
    <p style={{ color: "#c00000" }} role="status">
      Backend: {health.data?.status ?? "checking…"}
    </p>
  );
}
