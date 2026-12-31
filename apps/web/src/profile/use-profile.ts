import { useSyncExternalStore } from "react";
import { deleteProfile, getProfile, subscribeToProfile, updateProfile } from "./profile-store.ts";

/**
 * The Profile stored in this browser, or null when there is none, and the functions that change it.
 * Every component that uses it renders again after a change, also one from another tab.
 */
export function useProfile() {
  const profile = useSyncExternalStore(subscribeToProfile, getProfile);

  return { profile, updateProfile, deleteProfile };
}
