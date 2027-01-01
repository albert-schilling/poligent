import { z } from "zod";
import { MIGRATION_STEPS, migrateProfile } from "./profile-migrations.ts";
import { type Profile, type ProfileChanges, changeProfile } from "./profile.ts";

/** The `localStorage` key that holds the Profile. */
export const PROFILE_STORAGE_KEY = "poligent.profile";

/** The version of the Profile schema. A new migration step raises it. */
const SCHEMA_VERSION = MIGRATION_STEPS.length + 1;

/** Checks the frame around stored data. The Profile in it may be of any version, so it stays unchecked. */
const storedDataSchema = z.object({
  version: z.int().positive(),
  profile: z.unknown().optional(),
});

/** The functions to call after every change. */
const listeners = new Set<() => void>();

/** Holds the Profile only while the browser refuses to store it. */
let unsavedText: string | null = null;

/** What the stored text holds, and how many times it has changed since the page loaded. */
type StoredProfile = { text: string | null; profile: Profile | null; revision: number };

/** The last text read and its Profile, so the same text always gives the same object. */
let lastRead: StoredProfile = { text: null, profile: null, revision: 0 };

updateStoredData();
window.addEventListener("storage", handleStorage);

/** Returns the current Profile, or null when there is none. */
export function getProfile(): Profile | null {
  return readProfile().profile;
}

/**
 * Returns a number that goes up with each change of the Profile. Query keys hold it instead of the
 * Profile. It starts again with each page load, as the query cache does, so never store it.
 */
export function getProfileRevision(): number {
  return readProfile().revision;
}

/** Changes some Profile attributes and stores the Profile at once. Creates it when there is none. */
export function updateProfile(changes: ProfileChanges): void {
  storeProfile(changeProfile(getProfile() ?? {}, changes));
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

/** Parses the stored text again only when it changed. */
function readProfile(): StoredProfile {
  const text = unsavedText ?? readStorage();

  if (text !== lastRead.text) {
    lastRead = { text, profile: parseStoredProfile(text), revision: lastRead.revision + 1 };
  }

  return lastRead;
}

/** Returns the stored text, or null when there is none or storage is blocked. */
function readStorage(): string | null {
  try {
    return localStorage.getItem(PROFILE_STORAGE_KEY);
  } catch {
    return null;
  }
}

/** Stores the Profile, or keeps it in memory when the browser refuses. */
function storeProfile(profile: Profile): void {
  const text = JSON.stringify({ version: SCHEMA_VERSION, profile });

  try {
    localStorage.setItem(PROFILE_STORAGE_KEY, text);
    unsavedText = null;
  } catch {
    // Storage is blocked or full.
    unsavedText = text;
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
 * Stores a Profile of an older version in the current one, and removes data that holds no usable Profile,
 * since nobody could see or delete it.
 * Data of a newer version stays, so a tab that still runs an old version of the app doesn't delete it.
 */
function updateStoredData(): void {
  const text = readStorage();
  if (text === null) return;

  const version = storedDataSchema.safeParse(parseJson(text)).data?.version ?? 0;
  if (version > SCHEMA_VERSION) return;

  const profile = parseStoredProfile(text);
  if (!profile) clearStorage();
  else if (version < SCHEMA_VERSION) storeProfile(profile);
}

/** Returns the Profile in the current version, or null for text that holds no usable one. */
function parseStoredProfile(text: string | null): Profile | null {
  if (text === null) return null;

  const stored = storedDataSchema.safeParse(parseJson(text)).data;
  if (!stored || stored.version > SCHEMA_VERSION) return null;

  return migrateProfile(stored.profile, stored.version, MIGRATION_STEPS);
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
