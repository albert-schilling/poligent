# React

The web app uses React ([ADR 0001](../adr/0001-kotlin-spring-ai-and-react.md)).

## Rules

- Server state lives in the TanStack Query cache. Pushed updates (SSE, websockets) write into existing cache entries with `setQueryData`.
- Query keys never hold personal data, such as the Profile or a question to the chat, because keys show up in devtools and error messages. Use a counter that goes up with each change of the data, such as `useProfileRevision`, and read the data inside the `queryFn`. A hash can be guessed, and `crypto.randomUUID()` exists only on HTTPS and localhost. A counter starts again with each page load, so it needs a cache that lives in memory only.
- A streamed answer writes its parts into its own cache entry, in a shape that shows it is incomplete (`result: null`). The cache keeps the parts as a success when the user leaves midway.
- Local state: `useState` or `useReducer`. Shared state: React Context, or a Zustand store when re-renders must be controlled finely.
- State whose source is outside React, such as `localStorage`: a small store read through one hook with `useSyncExternalStore`, as `useProfile` does, or a Zustand store. The snapshot is the same object until the data changes.
- Data stored in the browser carries a schema version. A schema change that breaks stored data comes with a migration step, so users never enter it again (`profile-migrations.ts`).
- Derive values during render. Store only the source values.

## Styling

- shadcn/ui with Tailwind ([ADR 0010](../adr/0010-shadcn-with-tailwind-and-bem.md)). Design tokens are CSS variables in one file; components use the tokens, never raw values.
- shadcn components in `components/ui/` stay as the shadcn CLI writes them, with utility classes and `cva` variants, so updates still apply. Theme them through the tokens only.
- Our own components use BEM classes (`bill-card`, `bill-card__title`, `bill-card--changed`), built with `@apply` in a CSS file next to the component. Markup then names what a thing is, not how it looks.
- One-off layout tweaks, such as a margin between two blocks, may stay utility classes in the markup.
- A component CSS file starts with `@reference` to the main stylesheet. Tailwind v4 builds each CSS file on its own, so `@apply` can't see the theme without it.

## Stories

- Component docs and component tests come from the same stories, in Storybook. We don't use Chromatic, because it renders and stores the stories in its cloud.
- Every component outside `routes/` has stories, in `<name>.stories.tsx` next to it. They use CSF 4 factories: `preview.meta(...)`, then `meta.story(...)`.
- One story per state a user can see, such as loaded, loading, empty and error, named after the state. The TSDoc comments on the component and its stories become the text of its docs page.
- Every story runs as a test with accessibility checks, and a violation fails it. Fix the component instead of turning the check off.
- A story whose content arrives later has a `play` function that waits for it. Otherwise the check may see only the loading state.
- A story gets another state of the API with `simulate("ERROR")` in its `beforeEach` ([web](web.md#simulated-api)), or a single response with `worker.use(...)`. The preview resets the handlers after each story.

## Translations

- react-i18next with one JSON file per domain or entity and language: `src/i18n/locales/<language>/<namespace>.json`. Each file is a namespace. Texts that only concern the UI, such as confirm and cancel, go in `ui.json`.
- Keys are snake_case and name the content, not where the UI uses it: `non_matching`, not `list.empty.title`. The key for the value of an enum is the value in lower case, through `toLowerCase` in `lib/`, which keeps the exact type (`SELF_EMPLOYED` has the key `self_employed`).
- Terms are written as in the middle of a sentence (`employee`, `öffentlicher Dienst`) and capitalized where they stand alone, with the post-processor: `t("retired", { postProcess: CAPITALIZE })`. Whole sentences and button texts are written as shown.
- Plurals and contexts are separated with `__` (`staff_count__one`), so a `_` in a key has no meaning to i18next.
- Keys are typed, but variables and a plural's `count` are not, because the texts are JSON. A unit test compares the keys and variables of both languages. Test each text with variables or plurals in both.
- Tests and stories use the real texts. `TestProviders` gives each mount its own i18next instance, in German by default.
- Format dates without a time with `formatDate` and the language from `useLanguage`, and numbers inside texts with `{{count, number}}`.

## Accessibility

- Text that changes after the screen loads, such as a loading or status line, sits in a live region (`role="status"`), so screen readers announce it. Errors use `role="alert"`.
