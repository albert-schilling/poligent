import { z } from "zod";
import { type Profile, type ProfileChanges, changeProfile, profileSchema } from "./profile.ts";

/** The `localStorage` key that holds the Profile. */
export const PROFILE_STORAGE_KEY = "poligent.profile";

/** Raise it when stored Profiles no longer fit the schema. Older ones are then removed at startup. */
const SCHEMA_VERSION = 1;

/** Checks what `localStorage` holds: a Profile with the current schema version. */
const storedProfileSchema = z.object({
  version: z.literal(SCHEMA_VERSION),
  profile: profileSchema,
});

/** Checks for data that a newer version of the app stored. */
const newerVersionSchema = z.object({ version: z.number().gt(SCHEMA_VERSION) });

/** The functions to call after every change. */
const listeners = new Set<() => void>();

/** Holds the Profile only while the browser refuses to store it. */
let unsavedText: string | null = null;

/** The last text read and its Profile, so the same text always gives the same object. */
let lastRead: { text: string | null; profile: Profile | null } = { text: null, profile: null };

removeUnusableData();
window.addEventListener("storage", handleStorage);

/** Returns the current Profile, or null when there is none. */
export function getProfile(): Profile | null {
  const text = unsavedText ?? readStorage();

  if (text !== lastRead.text) lastRead = { text, profile: parseStoredProfile(text) };

  return lastRead.profile;
}

/** Changes some Profile attributes and stores the Profile at once. Creates it when there is none. */
export function updateProfile(changes: ProfileChanges): void {
  const profile = changeProfile(getProfile() ?? {}, changes);
  const text = JSON.stringify({ version: SCHEMA_VERSION, profile });

  try {
    localStorage.setItem(PROFILE_STORAGE_KEY, text);
    unsavedText = null;
  } catch {
    // Storage is blocked or full.
    unsavedText = text;
  }

  notifyListeners();
}

/** Deletes the Profile. */
export function deleteProfile(): void {
  unsavedText = null;
  clearStorage();
  notifyListeners();
}

/** Calls the listener after every change, also one from another tab. Returns how to stop that. */
export function subscribeToProfile(listener: () => void): () => void {
  listeners.add(listener);

  return () => {
    listeners.delete(listener);
  };
}

/** Takes over a change from another tab. The key is null when that tab cleared the whole storage. */
function handleStorage(event: StorageEvent): void {
  if (event.key !== PROFILE_STORAGE_KEY && event.key !== null) return;

  unsavedText = null;
  notifyListeners();
}

/** Tells every listener that the Profile may have changed. */
function notifyListeners(): void {
  for (const listener of listeners) listener();
}

/** Returns the stored text, or null when there is none or storage is blocked. */
function readStorage(): string | null {
  try {
    return localStorage.getItem(PROFILE_STORAGE_KEY);
  } catch {
    return null;
  }
}

/** Removes the stored text. */
function clearStorage(): void {
  try {
    localStorage.removeItem(PROFILE_STORAGE_KEY);
  } catch {
    // Storage is blocked. A Profile stored before that stays there, out of our reach.
  }
}

/**
 * Removes stored data that is corrupt, invalid or of an older version, since nobody could see or delete it.
 * Data of a newer version stays, so a tab that still runs an old version of the app doesn't delete it.
 */
function removeUnusableData(): void {
  const text = readStorage();

  if (text === null || parseStoredProfile(text)) return;
  if (newerVersionSchema.safeParse(parseJson(text)).success) return;

  clearStorage();
}

/** Returns null for text that is no valid Profile of the current version. */
function parseStoredProfile(text: string | null): Profile | null {
  if (text === null) return null;

  return storedProfileSchema.safeParse(parseJson(text)).data?.profile ?? null;
}

/** Returns null for text that is no JSON. */
function parseJson(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    // Not logged, because the parser's error quotes the text.
    return null;
  }
}
