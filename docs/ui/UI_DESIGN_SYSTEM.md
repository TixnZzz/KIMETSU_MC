# UI Design System

Direction CONFIRMED by Tin: anime Taisho-era, custom-drawn book/scroll (D-003, D-004). Roadmap's "Modern Cinematic RPG" = conflict O-04; this doc follows the confirmed direction until Tin says otherwise.
Also covers roadmap `COMPONENT_LIBRARY.md` and `ACCESSIBILITY_AND_SCALE.md` (one owner doc).
Reference master (pending VP-5): `CharacterBookScreen` + `FactionSelectionScreen`.

## Tokens (live in `client/ui/TaishoUi.java`)
| Group | Tokens |
|---|---|
| Paper | `PAPER #EBDDBE`, `PAPER_SHADE #DCCAA4`, `PAPER_FIBER #CDB78C`, `PAPER_DARK #B8A27A` |
| Ink | `INK #17120E`, `INK_SOFT #3B3129`, `INK_FADE #6E6152` |
| Wood / gold | `WOOD #4A2A18`, `WOOD_LIGHT #7A4A28`, `GOLD #D9A441` |
| Seal (accent, danger) | `HANKO #B8261E`, `HANKO_DARK #7C1510`, `HANKO_LIGHT #E0503F` |
| Human theme | Water palette tokens + wisteria (`#C9B2F0/#9B7FD0/#5E4796`, today hardcoded in `CharacterBookScreen`) |
| Demon theme | `BLOOD #C0182B`, `BLOOD_LIGHT #FF5A5F`, `BLOOD_DARK #5A0A16`, `BLOOD_OUTLINE #1E0408` |
| Misc | `SUN_*`, `CHECK_GREEN/BLACK` (ichimatsu) |
Rule: new colors go into `TaishoUi` first, screens reference tokens only (fix: move `INDIGO`, `THREAD`, `SLOT_FILL`, `RED_FILL`, `WISTERIA*` out of `CharacterBookScreen`).

## Components (existing `TaishoUi` helpers)
`washi` panel · `inkFrame` border · `scroll` + `roller` (makimono) · `hanko` seal · `checker` (ichimatsu) · `seigaiha` wave pattern · `enso` circle · `brushStroke` / `verticalBrush` · `verticalText` (nobori) · `text` scaled.
Missing, add when a screen needs it: button (states below), tab, tooltip, scroll list, slot, confirm dialog.

## States
| State | Look (PROPOSED) |
|---|---|
| default | ink on washi |
| hover | ink frame thicker + `GOLD` underline |
| pressed | 1 px down, `PAPER_SHADE` fill |
| selected | `HANKO` seal mark / faction color |
| disabled | `INK_FADE`, no hover; "Coming soon" text for locked (D-008) |

## Layout and scale
- Base canvas: book 366×204 GUI px (today). Must fit GUI scale 2, 3, 4 at 1920×1080 and scale 2 at 1366×768 without clipping.
- Text: vanilla font, min 0.75 scale (stat rows today). English only (D-001).
- Keyboard: every action reachable by key (A/D, Enter, Esc pattern from faction picker). Narration label on every interactive element (PROPOSED).
- Motion: 4-8 ticks ease-out for open/tab; no motion > 12 ticks.

## New screen rule
Use [templates/UI_SCREEN_TEMPLATE.md](../../templates/UI_SCREEN_TEMPLATE.md). Reuse tokens/components. Server-authoritative data only via sync payloads.
