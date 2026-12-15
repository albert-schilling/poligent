/** Health as the backend's Actuator reports it. */
export type Health = { status: string };

/** Fetches the backend's health. Throws when the backend can't be reached. */
export async function fetchHealth(signal?: AbortSignal): Promise<Health> {
  const response = await fetch("/actuator/health", { signal: signal ?? null });

  if (!response.ok) throw new Error(`Health check failed: ${response.status}`);

  return (await response.json()) as Health;
}
