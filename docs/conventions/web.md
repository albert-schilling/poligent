# Web

The frontend is a web app.

## Rules

- Vite with TanStack Router.
- The web app calls the backend only by relative URLs (`/api/...`, `/actuator/...`). Vite's dev proxy and nginx in production forward them, so no build holds a backend address and no CORS setup is needed.
- Stories run as tests in the Vitest project `storybook` ([react](react.md#stories)), all other tests in `unit`. Both are part of the `test` target.
- Component tests outside stories run in Vitest Browser Mode (Chromium through Playwright) with `vitest-browser-react`. Assert with `expect.element`, which retries until the page matches.
- Helpers for tests and stories live in `src/testing/`. App code never imports them; oxlint checks this.
- MSW answers network calls in tests. Each feature exports its default handlers, and a test overrides one with `worker.use(...)`. CI installs Chromium only when a web project is affected.
- Playwright for end-to-end tests, in their own project `apps/<app>-e2e` with `implicitDependencies` on the app and its backend, so `nx affected` runs them when either changes.
- End-to-end tests run against the whole Docker Compose stack, as users get it. Playwright's `webServer` runs `docker compose up --build`, waits until the backend answers through the web server, and stops it with SIGTERM. Locally, it reuses a running stack.
- A deployed build never falls back to a local address. Local defaults go in `.env.development`, not `.env`, which Vite also loads for production builds. A build that lacks a required value fails, or shows an error state, instead of calling localhost.

## Findings

- Vite's `resolve.conditions` replaces Vite's own `defaultClientConditions`. When you add a custom condition, list the defaults too.
- TanStack Router rewrites `routeTree.gen.ts` in its own style on every route change, so the format check fails. Add it to the formatter's ignore list.
- Headless Firefox gets no WebGL2 on CI runners without a GPU. Run WebGL tests in Firefox locally only.
- `msw init` writes `mockServiceWorker.js` into a public folder, which Vite copies into every build. Put it in `test-public/` and set `publicDir: mode === "test" ? "test-public" : "public"`, so production builds don't ship it.
- A Vitest fixture without dependencies needs `async ({}, use)`: Vitest reads the dependencies from that pattern. Disable `no-empty-pattern` on that line.
- Vitest writes into a project's `browser` object, so two projects that share one fail with "project name … was already defined". Set `browser` once in the root `test` config instead: with `extends: true`, each project gets its own copy.
- On a Storybook docs page, all stories share one page and so one set of MSW handlers. `docs.story.inline: false` gives each story its own iframe. The controls on the docs page then no longer change the story.
- Storybook sends a first telemetry event before it reads `main.ts`, so `disableTelemetry` there is not enough: the `storybook` commands also pass `--disable-telemetry`. `--no-version-updates` stops the update check of `storybook dev`.
- Storybook's toolbar globals don't reach stories in their own iframe on a docs page (`docs.story.inline: false`). A story with its own `globals` shows them there too, but then ignores the toolbar.
