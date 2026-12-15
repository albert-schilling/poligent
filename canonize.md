# Canonize from poligent

Since 6624468 (last canon update).

## Nx never connects to the cloud

- Status: open
- Source: nx.json, docs/conventions/nx-monorepo.md
- Topic: nx-monorepo.md
- Wording: No Nx Cloud: `neverConnectToCloud: true` in `nx.json`. CI keeps the Nx cache with GitHub's cache (`NX_CACHE_DIRECTORY: .nx/cache`).

## oxfmt skips vendored skills

- Status: open
- Source: .oxfmtrc.json
- Topic: typescript.md
- Wording: oxfmt's `ignorePatterns` lists `.agents/`. `npx skills` checks the hashes of installed skills, so formatting them breaks updates.

## canonize.md is checked in

- Status: open
- Source: AGENTS.md
- Topic: general.md, and the canonize skill
- Wording: A new or changed convention gets an item in `canonize.md` at the repo root, in the same change. The file is checked in, so candidates survive between sessions until `/canonize` files them.
