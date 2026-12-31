import { z } from "zod";
import { type Profile, type ProfileChanges, changeProfile, profileSchema } from "./profile.ts";

/** The `localStorage` key that holds the Profile. */
export const PROFILE_STORAGE_KEY = "poligent.profile";

/** Raise it when stored Profiles no longer fit the schema. Older ones are then dropped. */
const SCHEMA_VERSION = 1;

const storedProfileSchema = z.object({
  version: z.literal(SCHEMA_VERSION),
  profile: profileSchema,
});

const listeners = new Set<() => void>();

/** Holds the Profile only while the browser refuses to store it. */
let unsavedText: string | null = null;

/** The last text read and its Profile, so the same text always gives the same object. */
let lastRead: { text: string | null; profile: Profile | null } = { text: null, profile: null };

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

  try {
    localStorage.removeItem(PROFILE_STORAGE_KEY);
  } catch {
    // Storage is blocked, so it holds no Profile.
  }

  notifyListeners();
}

/** Calls the listener after every change, also one from another tab. Returns how to stop that. */
export function subscribeToProfile(listener: () => void): () => void {
  if (listeners.size === 0) window.addEventListener("storage", handleStorage);
  listeners.add(listener);

  return () => {
    listeners.delete(listener);
    if (listeners.size === 0) window.removeEventListener("storage", handleStorage);
  };
}

/** Takes over a change from another tab. The key is null when that tab cleared the whole storage. */
function handleStorage(event: StorageEvent): void {
  if (event.key !== PROFILE_STORAGE_KEY && event.key !== null) return;

  unsavedText = null;
  notifyListeners();
}

function notifyListeners(): void {
  for (const listener of listeners) listener();
}

function readStorage(): string | null {
  try {
    return localStorage.getItem(PROFILE_STORAGE_KEY);
  } catch {
    // Storage is blocked.
    return null;
  }
}

/** Returns null for text that is no valid Profile of the current version. */
function parseStoredProfile(text: string | null): Profile | null {
  if (text === null) return null;

  try {
    return storedProfileSchema.safeParse(JSON.parse(text)).data?.profile ?? null;
  } catch {
    // Not logged, because the parser's error quotes the text.
    return null;
  }
}
