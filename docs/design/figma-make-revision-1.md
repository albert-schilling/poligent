# Figma Make revision 1: Poligent

Paste everything below the line into Figma Make, in the existing Poligent file.

---

Please revise the Poligent prototype. Keep everything that is not mentioned here: the look, the tokens, the BEM classes with `@apply`, the shadcn components and the accessibility features are good.

## 1. Host the fonts yourself

Do not load fonts from Google Fonts or any other external server. In Germany this needs consent, and Poligent promises that nothing leaves the browser except the app's own calls. Add DM Sans and Newsreader as local font files (woff2) with `@font-face` and `font-display: swap`, and remove the `fonts.googleapis.com` import.

## 2. No official look

The Bundestag drawing with the caption "DEUTSCHER BUNDESTAG" can make Poligent look like an official government site. It is an independent tool. Remove the caption. Replace the building with a neutral motif that fits the line style, for example a stack of documents, a paragraph sign or a path with milestones. No government buildings, eagles, flags or seals anywhere.

## 3. Bills list first

On the Bills screen the large hero pushes the first bill halfway down the screen on desktop, and further on mobile. Remove the hero from the Bills screen. Start it with the page title "Gesetzesvorhaben" and the profile strip, then the controls and the list. Keep the hero on the Welcome screen only.

Show the Welcome screen as the start screen when no profile is stored. Once a profile exists, start on Bills.

## 4. Only defined profile attributes

The profile has exactly these attributes: Employment (several), Education (one), company size, public sector, job-seeking, retired, caring for relatives. Remove `shift` and `parent` from the Profile type, the sample profiles and the profile strip. Change the two sample profiles to:

- "Employee at a company with 300 staff", every answer filled in.
- "Freelancer who cares for a relative, profile half filled": Employment freelance and caring yes, everything else unknown.

Change the "Employed parents" sample group to a group that uses these attributes, for example "Employees in the public sector".

## 5. Distinct status colors

"Possibly", "High impact" and "Changed since your last visit" all use similar beige and brown tones, so they blur together. Keep amber for "Possibly" only. Give "High impact" a stronger, darker shade of the neutral scale with its bar icon. Show "Changed since your last visit" in the accent color (petrol), for example as a small dot plus label. Check that all pairs still meet WCAG AA contrast in light and dark mode.

## 6. Timeline: real steps only

Show only steps that have happened, with date and chamber. Do not list invented future steps. Below the last step, add one greyed line "Next possible step: …" derived from the current state:

- Introduced → committee referral in the Bundestag
- In deliberation → committee recommendation
- Decision ready → final vote in the Bundestag
- Passed → Bundesrat, then promulgation
- Enacted, Merged, Failed, Unknown → no next step

## 7. Correct sample data

- Promulgation is not a Bundesrat step. Show it as "Verkündet im Bundesgesetzblatt" with no chamber.
- The current electoral term is the 21st. Use printed paper numbers of the form "21/1234" and dates from 2025 and 2026.
- Keep the footer note that all bills and quotes are sample data.

## 8. Check mobile

Check every screen at 390 px width: Welcome, Setup, Bills, Bill detail, Ask, Profile, About, Tokens. The first bill card must be visible without scrolling on the Bills screen. The chat on the bill detail screen opens as a full screen sheet on mobile, not a side panel. The tab bar must not cover content or the chat input.
