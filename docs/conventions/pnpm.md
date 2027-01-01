# pnpm

pnpm manages the JavaScript packages, as `pnpm validate` in [nx-monorepo](nx-monorepo.md) assumes.

## Rules

- pnpm workspace. Versions shared by several projects live once in the `catalog` of `pnpm-workspace.yaml`. Projects reference them as `"catalog:"`.
- Node and pnpm versions are pinned in `.node-version` and the `packageManager` field of `package.json`.
- `minimumReleaseAge: 10080` enforces the minimum release age. For an urgent security fix, add that exact version to `minimumReleaseAgeExclude` and remove it again later.
- No dependency runs install scripts by default. Each one is listed in `allowBuilds` in `pnpm-workspace.yaml`, as `false` unless it needs its script, with a comment why.

## Findings

- Node 25 and newer ship without corepack, so `corepack enable` fails. A Dockerfile installs pnpm with `npm install -g` at the version in `packageManager`.
- `pnpm licenses list` exits with 0 and calls every license `Unknown` when the store is empty, so a check must fail on `Unknown`. It lists only the current platform's optional packages, so CI doesn't see those for macOS.
