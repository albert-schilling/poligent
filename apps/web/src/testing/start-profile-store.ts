/** Loads the Profile store again, as a new page does, and returns that new store. */
export async function startProfileStore(): Promise<typeof import("#/profile/profile-store.ts")> {
  // `vi.resetModules()` has no effect in the browser, but a new query makes a new module.
  return import(/* @vite-ignore */ `/src/profile/profile-store.ts?start=${crypto.randomUUID()}`);
}
