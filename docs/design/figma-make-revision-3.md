# Figma Make revision 3: Poligent

Paste everything below the line into Figma Make, in the existing Poligent file.

---

Revision 2 is done and works. A check at 390 px width found a few small issues, all on mobile. Fix only these, keep everything else as it is.

## 1. Setup review: labels break in the middle of words

On "Angaben prüfen" the field labels break inside words: "Beschäftig-ung", "Unternehm-ensgröße", "Öffentliche-r Dienst", "Angehörige-n". The "Bearbeiten" text button takes too much width, and `overflow-wrap: anywhere` on `.stepper-form__row` breaks the words.

On mobile, put the label on its own line above the value, with the edit action on the value's line. Remove `overflow-wrap: anywhere` there. Use `hyphens: auto` with `lang="de"` if a word still does not fit.

## 2. Setup progress bar uses browser colors

The `<progress>` bar shows the browser's default green and grey. Style it with the tokens: the track uses `--soft` and the value uses `--accent`, through `::-webkit-progress-bar`, `::-webkit-progress-value` and `::-moz-progress-bar`. It must look right in light and dark mode.

## 3. Setup step buttons on mobile

On mobile, "Zurück", "Überspringen" and "Weiter" wrap into three ragged, right-aligned rows. Below 768 px, stack them full width: the primary action ("Weiter" or "Profil bestätigen") on top, then "Überspringen", then "Zurück".

## 4. Small fixes

- Delete dialog: the confirm button "Mein Profil löschen" uses the accent color. Use the destructive style.
- Chat: after tapping a suggestion, move the focus back to the chat input.
- Footer: the "About" link is 40 px wide. Make every footer link at least 44 by 44 px.
- `public/favicon.png` is missing and returns 404. Add a simple favicon from the brand mark, or remove the link.
