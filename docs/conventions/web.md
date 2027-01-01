# Web

The frontend is a web app.

## Rules

- Vite with TanStack Router.
- The web app calls the backend only by relative URLs (`/api/...`, `/actuator/...`). Vite's dev proxy and nginx in production forward them, so no build holds a backend address and no CORS setup is needed.
- Stories run as tests in the Vitest project `storybook` ([react](react.md#stories)), all other tests in `unit`. Both are part of the `test` target.
- Component tests outside stories run in Vitest Browser Mode (Chromium through Playwright) with `vitest-browser-react`. Assert with `expect.element`, which retries until the page matches.
- Helpers for tests and stories live in `src/testing/`. App code never imports them; oxlint checks this.
- MSW answers network calls in tests. The handlers come from the [simulated API](#simulated-api) and from features whose endpoint exists, and a test overrides one with `worker.use(...)`. CI installs Chromium only when a web project is affected.
- Playwright for end-to-end tests, in their own project `apps/<app>-e2e` with `implicitDependencies` on the app and its backend, so `nx affected` runs them when either changes.
- End-to-end tests run against the whole Docker Compose stack, as users get it. Playwright's `webServer` runs `docker compose up --build`, waits until the backend answers through the web server, and stops it with SIGTERM. Locally, it reuses a running stack.
- A deployed build never falls back to a local address. Local defaults go in `.env.development`, not `.env`, which Vite also loads for production builds. A build that lacks a required value fails, or shows an error state, instead of calling localhost.

## Simulated API

- `src/simulation/` answers requests to endpoints the backend doesn't have yet, with invented sample data. The dev server, tests and stories share it. Once an endpoint exists, its handler goes, and the request reaches the backend.
- It runs in development only: `main.tsx` loads it behind `import.meta.env.DEV`, so production builds contain neither MSW nor the sample data. Other app code never imports it; oxlint checks this.
- Tests and stories switch it with `simulate("LOADING")`, `ERROR`, `EMPTY`, `OFFLINE`, or `ANSWERING` and `CUT_OFF` for the chat. Each test and story starts from the default again. They get no delays; only the dev server does.
- Offline is no error in TanStack Query: the query stays `pending` with `fetchStatus: "paused"`.
- Sample data is recognizable as invented and never links to a real document.
- MSW starts with `quiet: true` and, in the app, `onUnhandledFrame: "bypass"`. Otherwise it logs request bodies, which hold the Profile.

## Findings

- Vite's `resolve.conditions` replaces Vite's own `defaultClientConditions`. When you add a custom condition, list the defaults too.
- TanStack Router rewrites `routeTree.gen.ts` in its own style on every route change, so the format check fails. Add it to the formatter's ignore list.
- Headless Firefox gets no WebGL2 on CI runners without a GPU. Run WebGL tests in Firefox locally only.
- `msw init` writes `mockServiceWorker.js` into a public folder, which Vite copies into every build. Use the plugin from `msw/vite` instead: it serves the file to the dev server, Vitest and Storybook. In its default mode, builds don't ship it. With `mode: "worker-only"` they do, unlike the docs say, which only the Storybook build wants.
- `worker.stop()` of MSW waits for running handlers, so a test whose handler never answers (`delay("infinite")`) hangs without a timeout. `simulate("LOADING")` ends its requests at the reset.
- A Vitest fixture without dependencies needs `async ({}, use)`: Vitest reads the dependencies from that pattern. Disable `no-empty-pattern` on that line.
- Vitest writes into a project's `browser` object, so two projects that share one fail with "project name … was already defined". Set `browser` once in the root `test` config instead: with `extends: true`, each project gets its own copy.
- On a Storybook docs page, all stories share one page and so one set of MSW handlers. `docs.story.inline: false` gives each story its own iframe. The controls on the docs page then no longer change the story.
- Storybook sends a first telemetry event before it reads `main.ts`, so `disableTelemetry` there is not enough: the `storybook` commands also pass `--disable-telemetry`. `--no-version-updates` stops the update check of `storybook dev`.
- Storybook's toolbar globals don't reach stories in their own iframe on a docs page (`docs.story.inline: false`). A story with its own `globals` shows them there too, but then ignores the toolbar.
