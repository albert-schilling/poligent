# Storybook for component docs and tests

We document components in Storybook. Each story shows one state of a component, and Storybook's Vitest addon runs every story as a test in Chromium: it renders the story, runs its interactions and checks accessibility with axe. An accessibility violation fails the test. The stories are a Vitest project of their own next to the unit tests, so `pnpm validate` and CI run both.

For visual regression, Vitest's `toMatchScreenshot` will compare stories with baselines in the repo. It will run in the official Playwright Docker image, locally and in CI, because fonts and rendering differ between operating systems. Issue #51 adds it.

So one set of stories serves as docs, component tests and visual baselines, and no component leaves our machines and GitHub.

## Considered Options

- **Chromatic.** Storybook's own visual testing service, with a review page for changes. Rejected because it renders and stores the stories in its cloud, and tests should run locally.
- **Storybook's test-runner.** Runs the stories of a running Storybook through Jest and Playwright. Rejected because Storybook removed it in favour of the Vitest addon.
- **Lost Pixel.** Open-source visual regression for Storybook. Rejected because it is being sunset: its repository is archived.

## Consequences

- Every component outside `routes/` needs stories for its states. The rules are in [docs/conventions/react.md](../conventions/react.md#stories).
- axe finds only part of all accessibility problems. Keyboard use, focus order and what a screen reader says still need interaction tests or a manual check.
- MSW answers the network calls of stories, as in the other tests. We start it ourselves, because its Storybook addon doesn't support our MSW version.
- Storybook is a local tool. Its build is not deployed.
