# GitHub

CI workflows and Dependabot.

## CI

- Runs on every pull request and every push to main. A new push to a PR cancels its older run; runs on main always finish, so each can deploy (`concurrency` grouped by PR number or SHA, `cancel-in-progress` only for pull requests).
- `permissions` are set per workflow, read-only by default.
- Each job has a `timeout-minutes` of a few times its longest recent run, with a comment giving the run time and what can make it slower.
- Actions are pinned to commit SHAs with a `# vX.Y.Z` comment.
- Jobs share one composite setup action in `.github/actions/setup`.
- The `checks` job runs the repo's validate command (see [general](general.md)).
- End-to-end tests run in their own job, installing browsers only when a web project is affected. On failure, the report is uploaded as an artifact.
- Visual tests run in their own job, which only compares and has no write access ([web](web.md#visual-tests)). On failure, the images are uploaded as an artifact. Baselines are made locally.
- Deploys never overlap (a `concurrency` group without cancelling), and a deploy whose commit is no longer the head of main skips itself, so an environment never goes back to older code.
- Values that differ per environment live in the GitHub environment's variables, not in the workflow.

## Dependabot

- Weekly updates for every ecosystem in the repo: actions, packages and Docker images.
- `cooldown: default-days: 7` enforces the minimum release age. Security updates ignore the cooldown.
- Minor and patch updates are grouped per ecosystem. Majors get their own PR.
- `github-actions` covers `/` and `/.github/actions/*`: composite actions need their own folder entry.
- Dependabot updates a base image's tag and digest together. It ignores new minors and majors of nginx, because it can't tell stable from mainline, and new JDK majors. Move those by hand: nginx when it releases a new stable line (about every April), the JDK together with the toolchain in `apps/api/build.gradle.kts` and `.github/actions/setup/action.yml`.
- A Dependabot PR that updates the Node image fails until `.node-version` has the same version. Change it in that PR.
- Ignore what another tool updates: Nx minors and majors (`nx migrate`, see [nx-monorepo](nx-monorepo.md)).

## Findings

- An invalid workflow starts no jobs and shows only a failed run with nothing in it. Before pushing a workflow change, check that it parses with a YAML parser, then look at the CI run.
- Dependabot keeps SHA pins and updates the `# vX.Y.Z` comment next to them.
