import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { render } from "vitest-browser-react";
import { PROFILE_STORAGE_KEY, deleteProfile, updateProfile } from "./profile-store.ts";
import { useProfile } from "./use-profile.ts";

beforeEach(deleteProfile);
afterEach(() => {
  for (const frame of document.querySelectorAll("iframe")) frame.remove();
});

function ProfileView({ name }: { name: string }) {
  const { profile } = useProfile();

  return <p aria-label={name}>{JSON.stringify(profile)}</p>;
}

function ProfileButtons() {
  const { updateProfile: update, deleteProfile: remove } = useProfile();

  return (
    <>
      <button onClick={() => update({ retired: true })}>Update</button>
      <button onClick={remove}>Delete</button>
    </>
  );
}

/** Returns the storage of another document, whose changes reach this one as from another tab. */
function openOtherTab(): Storage {
  const frame = document.body.appendChild(document.createElement("iframe"));

  if (!frame.contentWindow) throw new Error("The iframe has no window");

  return frame.contentWindow.localStorage;
}

describe("useProfile", () => {
  test("updates every component that uses it", async () => {
    const screen = await render(
      <>
        <ProfileView name="first" />
        <ProfileView name="second" />
        <ProfileButtons />
      </>,
    );
    const first = screen.getByLabelText("first");
    const second = screen.getByLabelText("second");
    await expect.element(first).toHaveTextContent("null");

    await screen.getByRole("button", { name: "Update" }).click();
    await expect.element(first).toHaveTextContent('{"retired":true}');
    await expect.element(second).toHaveTextContent('{"retired":true}');

    await screen.getByRole("button", { name: "Delete" }).click();
    await expect.element(first).toHaveTextContent("null");
    await expect.element(second).toHaveTextContent("null");
  });

  test("follows an update from another tab", async () => {
    const screen = await render(<ProfileView name="view" />);

    openOtherTab().setItem(PROFILE_STORAGE_KEY, '{"version":1,"profile":{"jobSeeking":true}}');

    await expect.element(screen.getByLabelText("view")).toHaveTextContent('{"jobSeeking":true}');
  });

  test.each<[string, (storage: Storage) => void]>([
    ["deletes the Profile", (storage) => storage.removeItem(PROFILE_STORAGE_KEY)],
    ["clears the storage", (storage) => storage.clear()],
  ])("shows no Profile when another tab %s", async (_, change) => {
    updateProfile({ retired: true });
    const screen = await render(<ProfileView name="view" />);
    await expect.element(screen.getByLabelText("view")).toHaveTextContent('{"retired":true}');

    change(openOtherTab());

    await expect.element(screen.getByLabelText("view")).toHaveTextContent("null");
  });
});
