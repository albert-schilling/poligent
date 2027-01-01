# Web

The frontend is a web app.

## Rules

- Vite with TanStack Router.
- The web app calls the backend only by relative URLs (`/api/...`, `/actuator/...`). Vite's dev proxy and nginx in production forward them, so no build holds a backend address and no CORS setup is needed.
- Stories run as tests in the Vitest project `storybook` ([react](react.md#stories)), all other tests in `unit`. Both are part of the `test` target. A third project, `visual`, compares screenshots of the stories and has its own target ([visual tests](#visual-tests)).
- Component tests outside stories run in Vitest Browser Mode (Chromium through Playwright) with `vitest-browser-react`. Assert with `expect.element`, which retries until the page matches.
- Helpers for tests and stories live in `src/testing/`. App code never imports them; oxlint checks this.
- MSW answers network calls in tests. Each feature exports its default handlers, and a test overrides one with `worker.use(...)`. CI installs Chromium only when a web project is affected.
- Playwright for end-to-end tests, in their own project `apps/<app>-e2e` with `implicitDependencies` on the app and its backend, so `nx affected` runs them when either changes.
- End-to-end tests run against the whole Docker Compose stack, as users get it. Playwright's `webServer` runs `docker compose up --build`, waits until the backend answers through the web server, and stops it with SIGTERM. Locally, it reuses a running stack.
- A deployed build never falls back to a local address. Local defaults go in `.env.development`, not `.env`, which Vite also loads for production builds. A build that lacks a required value fails, or shows an error state, instead of calling localhost.

## Visual tests

- Each story has a baseline, a PNG in `__screenshots__/` next to it. `pnpm nx test-visual web` takes a screenshot of each story after its `play` function and compares the two. CI runs the same command in its own job.
- The tests need Docker, so they are not part of `test` or `pnpm validate`. Run them yourself after a change to what a story shows.
- After an intended change, `pnpm nx update-visual web` writes the changed and missing baselines and deletes those without a story. Look at each changed image before you commit it, and review it in the PR, where GitHub shows the old and the new one side by side.
- After a failure, the images are in `apps/web/.vitest/attachments/`, in CI in the artifact `visual-diffs`: `…-actual` is the new screenshot, `…-diff` marks the changed pixels. If the size changed, there is no `…-diff`. If the baseline is missing, the new screenshot is `…-reference`.
- Only `update-visual` makes baselines. The browser runs in the Linux image of the installed Playwright version, always as amd64, because other systems render fonts differently. A Playwright update can change the baselines, so update them in the same PR.
- CSS animations are stopped for the screenshot. A story that keeps changing through JavaScript fails, and one with late content needs a `play` function that waits for it ([react](react.md#stories)).
- Not checked, and nothing fails: a story tagged `!test`, a re-exported story, and content that doesn't add to the page's height, such as the end of a scroll area or of a fixed dialog higher than the viewport.

## Findings

- Vite's `resolve.conditions` replaces Vite's own `defaultClientConditions`. When you add a custom condition, list the defaults too.
- TanStack Router rewrites `routeTree.gen.ts` in its own style on every route change, so the format check fails. Add it to the formatter's ignore list.
- Headless Firefox gets no WebGL2 on CI runners without a GPU. Run WebGL tests in Firefox locally only.
- `msw init` writes `mockServiceWorker.js` into a public folder, which Vite copies into every build. Put it in `test-public/` and set `publicDir: mode === "test" ? "test-public" : "public"`, so production builds don't ship it.
- A Vitest fixture without dependencies needs `async ({}, use)`: Vitest reads the dependencies from that pattern. Disable `no-empty-pattern` on that line.
- Vitest writes into a project's `browser` object, so two projects that share one fail with "project name … was already defined". Set `browser` once in the root `test` config instead: with `extends: true`, each project gets its own copy.
- On a Storybook docs page, all stories share one page and so one set of MSW handlers. `docs.story.inline: false` gives each story its own iframe. The controls on the docs page then no longer change the story.
- Storybook sends a first telemetry event before it reads `main.ts`, so `disableTelemetry` there is not enough: the `storybook` commands also pass `--disable-telemetry`. `--no-version-updates` stops the update check of `storybook dev`.
- A Vitest screenshot ends at the viewport, and the test passes with the rest cut off. `src/testing/match-baseline.ts` makes the viewport as high as the story and fails when that isn't enough.
- By default, Vitest compares screenshots so loosely that a gray 10% lighter passes, and a share of allowed pixels (`allowedMismatchedPixelRatio`) hides a whole small story. With the same browser everywhere, `threshold: 0` and no allowed pixels work.
- Playwright's `run-server` is meant to exit when its stdin closes, but notices it only while something reads stdin (`process.stdin.resume()`). With that, the container also ends when the process that started it is killed.
- Storybook's toolbar globals don't reach stories in their own iframe on a docs page (`docs.story.inline: false`). A story with its own `globals` shows them there too, but then ignores the toolbar.
