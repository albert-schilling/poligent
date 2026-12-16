# shadcn/ui with Tailwind, BEM classes in our own components

The web app uses shadcn/ui on Tailwind. Design tokens are CSS variables in one file, and every component uses them. shadcn components stay as the shadcn CLI writes them and are themed through the tokens only. Our own components use BEM classes (`bill-card__title`), built with `@apply` in a CSS file next to each component. Utility classes in markup are kept for small one-off layout tweaks.

## Considered Options

- **Utility classes everywhere (shadcn's default).** Least setup, and it matches most examples and AI output. Rejected for our own components because long class lists hide what an element is and make markup hard to read and review.
- **BEM with `@apply` everywhere, shadcn included.** Rejected because shadcn code is copied into the repo and built on utility classes and `cva` variants: rewriting it breaks updates through the shadcn CLI. Tailwind's docs also advise against heavy `@apply`.
- **Headless primitives (Radix or Base UI) with plain CSS or CSS Modules.** Full control over styles, but we would build and style every component ourselves, and Figma Make prototypes would not carry over.
- **A styled library such as MUI or Mantine.** Ready-made, but its own look is hard to change into the calm, non-corporate style we want, and its theme system replaces our token file.

## Consequences

- The Figma Make prototype is built on shadcn and Tailwind too, so its tokens and base components carry over directly.
- Each component CSS file starts with `@reference` to the main stylesheet, because Tailwind v4 builds every CSS file on its own.
- Two styles live side by side: utilities inside `components/ui/`, BEM everywhere else. The rules are in [docs/conventions/react.md](../conventions/react.md).
