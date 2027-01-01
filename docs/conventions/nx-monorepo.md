# Nx monorepo

The repo is an Nx monorepo for the backend and the web app ([ADR 0002](../adr/0002-nx-with-gradle.md)).

## Rules

- Apps live in `apps/`, libs in `libs/`, repo scripts in `tools/`. Apps import from libs only. Libs never import from apps.
- Every project but the Gradle root gets a `type:` tag (`app`, `lib`, `tool` or `e2e`) and a `scope:` tag (`shared` or one per client, here `web`). Clients may use `shared`, never each other. The backend is `shared`, since every client calls it.
- `@nx/conformance` enforces both with its rule `enforce-project-boundaries`, set up in `nx.json`. `nx conformance:check` runs in `validate:repo`, not in lint or the pre-commit hook. A project with a missing or unknown tag fails once it has a dependency or something depends on it.
- A new client goes into both scope patterns (`/^scope:(web|shared)$/`), the one for `app`, `lib` and `tool` and the one for `e2e`, and gets its own `scope:` constraint. Without the pattern, its type goes unchecked and nothing reports it.
- The Gradle root project `poligent` is tagged `type:root` in the root `project.json` and has its own constraint: it may depend on `shared` projects only. Files directly in `tools/` belong to it, so they can't import from `web`.
- Nx settings (name, tags, extra targets) go in each project's `project.json`, never in the `nx` field of `package.json`.
- No Nx Cloud: `neverConnectToCloud: true` in `nx.json`. CI keeps the Nx cache with GitHub's cache (`NX_CACHE_DIRECTORY: .nx/cache`).
- `pnpm validate` is the command that runs locally what CI runs. Repo-wide checks (format, Nx sync, module boundaries, licenses, workspace-wide tools) are `pnpm validate:repo`. `validate` runs them, then lint, typecheck, test and build of the affected projects. Lint warnings fail through oxlint's config (see [typescript](typescript.md)), so `validate` needs no `ci` configuration.

## CI

- The shared setup action restores the Nx cache, installs pnpm and Node from `.node-version` and runs `pnpm install --frozen-lockfile`. Its cache key includes the job name, so parallel jobs don't overwrite each other.
- Jobs that run `nx affected` call `nrwl/nx-set-shas` themselves, so jobs with deploy rights don't need `actions: read`.

## Findings

- Nx minor and major updates ship code migrations that only `nx migrate` runs. Update them with `nx migrate <version>` (old enough, see [general](general.md)), `nx migrate --run-migrations`, then delete `migrations.json`. Dependabot only takes Nx patches.
- A package script whose name is an Nx command (`migrate`, `release`, `graph`, …) can't be run as `pnpm nx <name> <project>`: Nx runs its own command. Name targets so they don't shadow one.
- Nx counts a file towards no project unless it lies under a project's folder, so a change only to such a file triggers no affected target. Make the folder a project without targets and add it to `implicitDependencies` where a check depends on it.
- `nx affected` in CI needs the full git history (`fetch-depth: 0`) and `nrwl/nx-set-shas` to find the last green commit on main. That action needs `actions: read`.
- `nx` and `lefthook` need no install script: Nx's only updates the Nx Cloud client, lefthook's only runs `lefthook install`, which the `prepare` script already does.
- `@nx/gradle` caches the `licensee` target but doesn't know that it depends on the build file and the allowed licenses, so `nx licensee api` can return an old result. `validate:licenses` calls `./gradlew` directly.
- Nx counts `buildSrc` to the root project, so a change there triggers no target of the Gradle apps. Its tests and lint run in the repo-wide checks.
- `@nx/conformance` checks every edge of the project graph, also Gradle's and those from `implicitDependencies`, so all projects need tags. A project that matches no constraint may depend on nothing. With one constraint per tag, though, a project with one known tag passes unchecked for the other. So every constraint but the root project's asks for both a known type and a known scope (`allSourceTags`). A project without dependencies isn't checked until something depends on it.
- `@nx/conformance` writes its result to `dist/conformance-result.json` by default. `outputPath: false` turns that off, since nothing reads the file.
- The oxlint plugin `@nx/oxlint/boundaries-plugin` is experimental, brings in ESLint packages and skips the check when Nx's cached project graph is missing.
