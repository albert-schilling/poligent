# Figma Make prompt: Poligent web app

Paste everything below the line into Figma Make.

---

Build a clickable, responsive prototype of **Poligent**, a web app for mobile (390 px) and desktop (1440 px).

## What Poligent is

Poligent tells people in Germany whether a federal labor-law bill that is still going through parliament could affect them, before it is passed. The user describes their situation once (their Profile). Poligent lists the bills in progress that may affect them, explains how and why, and cites the official documents. A chat answers follow-up questions with sources. It is an informational aid, not legal advice.

Target user: employees in Germany, not lawyers and not companies. Most have never followed a bill through parliament.

## Look and feel

- Light, calm and very professional, but trustworthy and personal, not corporate or governmental. Think of a well-made independent newspaper or a good personal finance app, not a ministry website or a SaaS dashboard.
- Lots of white space, few borders, soft surfaces, clear hierarchy. One muted accent color.
- Politically neutral: do not use party colors as accents (red, black, green, yellow, bright blue, purple) and no German flag colors. Suggested accent: deep petrol or ink. Warm off-white background.
- Typography: a readable serif for headings and quotes (for example Source Serif 4 or Newsreader), a humanist sans for UI and body text (for example Inter or Source Sans 3). Body text at least 16 px.
- Plain, friendly language, addressing the user directly ("This bill could change your working time"). Uncertainty is stated openly, never hidden.
- Quotes from official documents always stay in German, set in the serif font, with a source line below.
- Light mode first. Also define a dark mode with the same tokens.
- WCAG 2.2 AA: contrast, visible focus rings, touch targets at least 44 px. Status is never shown by color alone: always add a label or icon.

## Design tokens

Define all tokens as CSS variables in one file (`src/styles/tokens.css`) and use them everywhere; no hard-coded values in components. Add a "Tokens" screen in the prototype that shows them all. Include:

- Color, semantic: background, surface, surface-raised, border, text, text-muted, accent, accent-contrast, focus, info, warning, danger, success.
- Color, domain (each with background, text and border, plus an icon):
  - Legislative state: Introduced, In deliberation, Decision ready, Passed, Enacted, Merged, Failed, Unknown. These show progress, not good or bad: use one neutral scale that gets stronger as a bill advances, grey for Merged and Failed, and a clear warning look for Unknown.
  - Verdict: Relevant, Possibly relevant, Not relevant.
  - Match: Yes, Possibly, No.
  - Impact level: High, Medium, Low.
  - "Changed since your last visit" highlight.
- Typography: font families, a type scale (xs to 3xl), weights, line heights.
- Spacing scale (4 px base), radii, shadows (subtle), borders.
- Motion: durations and easing; respect reduced motion.
- Breakpoints: mobile under 768 px, tablet 768 to 1023 px, desktop from 1024 px.

## Navigation

- Mobile: bottom tab bar with Bills, Ask, Profile. Top bar with logo, language switch (DE / EN) and an info button.
- Desktop: top bar with logo, Bills, Ask, Profile, About and the language switch. Content in a centered column, max about 1200 px. On the bill detail screen, the chat opens as a side panel on the right instead of a new screen.

## Screens

1. **Welcome.** What Poligent does in one sentence, three short points (bills still in parliament, matched to your situation, every answer with sources), a "Not legal advice" note, and the button "Describe my situation". Note: "Your profile stays in your browser. No account."
2. **Profile setup.** A short step-by-step form, one topic per step, with progress and a "Skip, I don't know" option on every step (missing answers are allowed and mean "unknown"):
   - Employment, several possible: employee, intern, civil servant, self-employed or freelancer, employer.
   - Education, at most one: pupil, apprentice, dual student, student, none.
   - Company size (number of staff, or a range).
   - Public sector: yes, no, don't know.
   - Job-seeking: yes or no. Retired: yes or no. Caring for relatives: yes or no.
   - A summary step to review and confirm.
3. **Bills list (home).** By default only bills that may affect the user, sorted by impact. Each card shows: short title, one-line plain summary, Legislative state badge, Match (yes or possibly), highest Impact level, last step and its date, and a "Changed since your last visit" marker when new. Controls: toggle "Matching my profile / All labor-law bills", sort, and filter by state. A small banner shows the user's profile in one line with "Edit".
4. **Bill detail.**
   - Header: title, Legislative state badge, who introduced it, last updated.
   - A clear note on how open the outcome is, worded by state (for example "Still in committee. The text can still change." or, for Unknown, a strong warning).
   - "How this could affect you": one card per Effect, with the Affected group, what changes, Impact level, Match for this profile and why ("Possibly, because your company size is unknown"), and a German quote with its source (document name, number, page, link).
   - Timeline of procedure steps with date and chamber (Bundestag or Bundesrat), the current step highlighted, the expected next steps greyed.
   - If enacted: entry into force dates.
   - Official documents list.
   - Button "Ask about this bill" that opens the chat with this bill as context.
5. **Ask (chat).** Multi-turn chat about the user's profile and the bills. Show:
   - Suggested first questions.
   - An answer that streams in, with a Verdict card at the top (Relevant, Possibly relevant, Not relevant), then the reasoning, then numbered citations that open the quote and link to the bill.
   - A "Nothing found" answer that says no bill in progress seems to affect them, and what Poligent covers.
   - A small note: "Not legal advice. This chat is not saved."
   - Context chip when the chat is about one bill, removable.
6. **Profile.** Shows all answers, each editable, unknown ones marked as such. Buttons "Edit" and "Delete my profile" with a confirmation dialog.
7. **About and limits.** Not legal advice; covers federal labor law only, not state or EU law or ministry drafts; relevance is a best-effort AI assessment and can miss things; where the data comes from (Bundestag DIP); privacy in plain words.
8. **Tokens.** All design tokens and the main components with their states.

Also design these states: loading (skeletons), error with retry, empty list, offline, a bill in state Unknown, and a very long German bill title (they can be over 100 characters; show a short title and the full title on the detail screen).

## Components

Build reusable components with clear names, for example: AppShell, TopBar, TabBar, Button, IconButton, Chip, StateBadge, VerdictBadge, MatchBadge, ImpactLabel, ChangedMarker, BillCard, EffectCard, Quote (German quote with source), Citation, Timeline, StepperForm, ChatMessage, VerdictCard, Banner, Dialog, Skeleton, EmptyState, ErrorState, LanguageSwitch. Show each with its variants on the Tokens screen.

## Content and data

- All UI text in English and German, in one strings file per language (`src/i18n/en.ts`, `src/i18n/de.ts`), switchable at runtime. German is the default.
- Mock data in `src/data/`, typed with TypeScript. Use 6 to 8 realistic sample bills about labor law (for example working time recording, minimum wage, pay transparency, parental leave, temporary agency work, apprenticeship pay), spread across all Legislative states including Unknown, Merged and Failed. Mark them clearly as sample data in the UI footer.
- Use these terms in code: Procedure (a bill in parliament), ProcedureStep, LegislativeState, Profile, Effect, AffectedGroup, ImpactLevel, Match, Verdict, Citation, PrintedPaper.
- Two sample profiles to switch between on the Tokens screen: "Employee in shift work at a company with 300 staff" and "Freelancer who is also a parent, profile half filled".

## Code

- React with TypeScript, Tailwind using the CSS variables above, functional components, no backend calls.
- Use shadcn/ui for the base components, themed through the token variables. Leave the shadcn component code as shadcn generates it.
- Our own components (everything listed under Components that shadcn does not provide) use BEM class names, for example `bill-card`, `bill-card__title`, `bill-card--changed`. Build those classes with Tailwind's `@apply` in a CSS file next to each component, starting with `@reference` to the main stylesheet. Keep utility classes in the markup only for small one-off layout tweaks.
- One folder per screen, shared components in `src/components/`.
- Keep the code clean and readable: it will be the reference for the real frontend.
