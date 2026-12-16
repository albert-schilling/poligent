# Figma Make revision 2: Poligent

Paste everything below the line into Figma Make, in the existing Poligent file.

---

You ran out of tokens during the last revision. Most of it is done: please do not redo it. Done and to keep:

- Self-hosted DM Sans and Newsreader, no Google Fonts.
- The new document-and-path illustration, without caption, on Welcome only.
- Bills screen starting with the title and the profile strip; Welcome as start screen without a profile.
- Profile with only the seven attributes, and the new sample profiles.
- The new colors for High impact and Changed.
- Timeline with real steps only and the "Next possible step" line.
- Sample data in the 21st electoral term, promulgation without chamber.
- Chat as a full screen sheet on mobile.

Only these items are still open. Keep each change small.

## 1. Check the build

Make sure the project compiles without TypeScript errors and every screen renders. Remove strings from `de.ts` and `en.ts` that no code uses any more (for example `lastStep`, `openDoc`, `group`, `source`, `paper`).

## 2. Check every screen at 390 px

Go through Welcome, Setup (every step and the review), Bills, Bill detail, Ask, Profile (with the delete dialog), About and Tokens at 390 px width, in light and dark mode. Fix only what is broken:

- No horizontal scrolling, no cut-off text, no overlapping badges.
- On Bills, the first bill card is visible without scrolling.
- The tab bar never covers content, buttons or the chat input.
- Touch targets are at least 44 px.

## 3. Focus when the chat opens

When "Ask about this bill" opens the chat, move the focus to the chat input, on desktop and mobile. When the chat closes, return focus to the button (this already works).

## 4. One warning color for Unknown

The Unknown badge is now rose, but the warning banner on an Unknown bill is amber. Use the rose Unknown tokens for that banner too, so Unknown has one look. Keep amber for "Possibly" and the offline banner.

## 5. Own icon for the Federal Council step

The "Considered by the Bundesrat" timeline step reuses the clock icon of "In deliberation". Give it its own neutral icon, for example `Users` or `Scale` from lucide. No government buildings, eagles or flags.
