# Canonize from poligent

Since 43db47b (last canonize run).

## import/extensions ignores packages

- Status: open
- Source: .oxlintrc.json, docs/conventions/typescript.md
- Topic: typescript.md
- Wording: `import/extensions: always` also flags package imports such as `react`. Set `ignorePackages: true`, so only our own files need an extension.

## Formatters skip TanStack Router's route tree

- Status: open
- Source: .oxfmtrc.json
- Topic: web.md
- Wording: Formatters skip `routeTree.gen.ts`. TanStack Router rewrites it in its own style on every route change.

## No corepack in Node 25+

- Status: open
- Source: apps/web/Dockerfile, docs/conventions/web.md
- Topic: web.md
- Wording: Node 25 and newer ship without corepack. A Dockerfile installs the pnpm version from `packageManager` with `npm install -g`.

## Relative backend URLs

- Status: open
- Source: apps/web/vite.config.ts, apps/web/nginx.conf, docs/conventions/web.md
- Topic: web.md
- Wording: The app calls only relative URLs (`/actuator/...`). Vite's dev proxy and nginx in production forward them to the backend, so no build holds a backend address.

## Component tests in Vitest Browser Mode with MSW

- Status: open
- Source: apps/web/vite.config.ts, apps/web/src/lib/test.ts, docs/conventions/web.md
- Topic: web.md
- Wording: Component tests run in Vitest Browser Mode (Chromium through Playwright), rendered with `vitest-browser-react`. Assertions use `expect.element`, which retries until the page matches. MSW answers network calls: each feature exports its default handlers, and a test overrides one with `worker.use(...)`. CI installs Chromium only when a web project is affected.

## MSW worker stays out of production builds

- Status: open
- Source: apps/web/vite.config.ts
- Topic: web.md
- Wording: `msw init` writes `mockServiceWorker.js` into a public folder, which Vite copies into every build. Put it in `test-public/` and set `publicDir: mode === "test" ? "test-public" : "public"`, so production builds don't ship it.

## Vitest fixtures need an empty pattern

- Status: open
- Source: apps/web/src/lib/test.ts
- Topic: typescript.md
- Wording: A Vitest fixture without dependencies needs `async ({}, use)`: Vitest reads the dependencies from that pattern. Disable `no-empty-pattern` on that line.

## End-to-end tests run against the whole Compose stack

- Status: open
- Source: apps/web-e2e/, docs/conventions/web.md
- Topic: web.md (replaces "`nx e2e` starts the dev server first")
- Wording: Playwright for end-to-end tests, in their own project `apps/<app>-e2e` with `implicitDependencies` on the app and the backend, so `nx affected` runs them when either changes. They run against the whole Docker Compose stack, as users get it: Playwright's `webServer` runs `docker compose up --build`, waits until the backend answers through the web server, and stops it with SIGTERM. Locally, an already running stack is reused.

## e2e projects get their own type tag

- Status: open
- Source: apps/web-e2e/project.json, docs/conventions/nx-monorepo.md
- Topic: nx-monorepo.md
- Wording: End-to-end projects get the tag `type:e2e`, next to `app`, `lib` and `tool`.
