# Figma Make revision 4: Poligent

Paste everything below the line into Figma Make, in the existing Poligent file.

---

Revision 3 is done and works: please do not redo it. A new check at 390 px width found a few small issues. Fix only these and keep each change small.

## 1. Favicon

`public/favicon.png` is missing, and the page has no favicon link, so the browser gets a 404. Add a simple SVG favicon based on the brand mark (the open book on the accent color) as `public/favicon.svg`, and link it in `index.html`.

## 2. Setup, company size: the number field is invisible

On "Wie viele Beschäftigte hat Ihr Unternehmen?" the number input has no border or background. "Beschäftigte" looks like plain text, so nobody sees that they can type a number. Style `.stepper-form__option input[type="number"]` as a real input: border with `--border`, background `--surface`, radius `--radius-md` and at least 44 px tall. Put a clear label such as "Anzahl Beschäftigte" above it, then the three ranges as the alternative.

## 3. Profile table on mobile

The profile table uses three columns and gets ragged at 390 px. "300 Beschäftigte" breaks onto two lines and sits out of line with the other values, and the rows reach slightly wider than the rest of the content. On mobile, use the same layout as the Setup review: the label on its own line, then the value with the edit button on the right.

## 4. Profile buttons on mobile

"Profil bearbeiten" and "Mein Profil löschen" are left-aligned and have different widths. On mobile, stack them full width like the Setup buttons, with "Profil bearbeiten" on top.

## 5. Bills filter switch

"Passend zu meinem Profil" wraps to two lines while "Alle Vorhaben" stays on one, so the switch looks uneven. Use the shorter labels "Für mich" and "Alle" (English: "For me" and "All"), or give both halves the same height and alignment.

## 6. Chat input focus ring

The focused chat input shows its own outline inside the form's rounded border, which looks like a double frame. Show the focus ring on the form with `.chat__form:focus-within` and remove the input's own outline. The focus must still be clearly visible.
