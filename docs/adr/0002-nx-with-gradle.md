# Nx monorepo with Gradle for the backend

The repo is an Nx monorepo that holds the Kotlin backend, the TypeScript frontend and the eval suite. One task graph covers build, test and eval, and CI can use `nx affected` and caching. The backend builds with Gradle (Kotlin DSL), and Nx reads its tasks through the official `@nx/gradle` plugin.

## Considered Options

- **Gradle alone.** It is the standard for Kotlin and would be enough for the backend, but it doesn't cover the TypeScript frontend. Nx is worth its cost here because both languages share one repo.
- **No Nx (pnpm workspaces plus a Makefile).** Simpler at 2–3 projects, but gives up the task graph and the CI story.
