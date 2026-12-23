---
id: DRAFT-21
title: >-
  Colour and shape consistency: calendar colours, chips on the selected day,
  event colours, card radii
status: Draft
assignee: []
created_date: '2026-12-16T11:17:40Z'
updated_date: '2026-12-23T17:52:25Z'
labels:
  - design-review
  - ui
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Merged by the coordinator on the owner's instruction (2026-12-23) from DRAFT-21, DRAFT-22, DRAFT-43, DRAFT-77. Each part is kept in full below.

## Part from DRAFT-21: Device-calendar colours converge after harmonise + tone mapping

Found while implementing TASK-57.19 (`calendarDisplayColor`, harmonise toward `scheme.primary` then T40 light / T80 dark, chroma capped at 48).
Several Google Calendar defaults become nearly identical, which makes calendars harder to tell apart in the agenda, day sheet and System calendars:
- Dark: Blueberry `#ABC7FF` vs Lavender `#A9C7FF`; Tomato `#FFB2B9`, Flamingo `#FFB2BD`, Tangerine `#FFB3B1` and the walkthrough FAMILY colour are within a few units of each other.
- Light: Banana becomes olive `#6B5F00`.
- Under a holiday theme or Material You the hues rotate toward that primary (up to 15°), so warm colours drift further together (e.g. Rosh Hashanah: Banana, Tangerine and Flamingo all read brown/gold; see `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/rh_light_agenda.png`).
Data: `/Users/daniel/.paseo/evidence/task-57.19/impl/harmonised-mcu.json`.
Proposal: decide whether distinguishability matters more than the M3 custom-colour recipe. Options: keep the input tone when it already passes 3:1, harmonise toward Levana's fixed primary instead of the holiday/wallpaper primary, or skip harmonisation and only tone-map.

## Part from DRAFT-22: Primary-family chips merge with the selected day cell

Found in TASK-57.19. Chips now use `primaryContainer` / `onPrimaryContainer` (parsha, candles, Torah and Modern holidays). On the selected day the cell itself is `primaryContainer`, so those chips lose their outline and read as plain text (text contrast stays 7.2:1).
Evidence: `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/light_month_shabbat_selected.png`, `dark_month_shabbat_selected.png`.
Proposal: on the selected cell, draw primary chips on `surfaceContainerLowest`/`surface`, or use the inverse pair, so they keep a visible edge.

## Part from DRAFT-43: Event colour differs between month-grid chips and Agenda/day-sheet rows

Found during TASK-57.4.6. The owner accepted option C (kind-coloured bar) on the Figma page "TASK-57.4.6 — Event rows": my events use primary, birthdays tertiary, device events their calendar's colour. The month grid's event-name chips (TASK-57.4.10, `ui/calendar/DayChips.kt`) show every personal event and birthday with the TERTIARY tone, and primary is also the colour of Torah-holiday tints and parsha chips. So a personal event is tertiary in the grid but primary in the Agenda and day sheet.

Proposal: pick one colour per kind and use it in both places (e.g. my events and birthdays tertiary in the rows too, or split the grid chips by kind). Owner decision; no code change until then.

## Part from DRAFT-77: Card corner radii: Agenda and calendar-selection cards hardcode 16dp, outside the shape scale

Found while writing specs/DESIGN.md (TASK-136). The theme's shapes are small 12dp, medium 18dp, large 24dp (`ui/theme/Theme.kt`), and day cards use `MaterialTheme.shapes.medium`. Other cards hardcode their radius instead:
- `ui/agenda/AgendaScreen.kt` `AgendaCard`: `RoundedCornerShape(16.dp)`, between small and medium.
- `ui/calendarselection/CalendarSelectionScreen.kt:173`: `RoundedCornerShape(16.dp)`.
- `ui/zmanim/ZmanimScreen.kt:87`: `RoundedCornerShape(18.dp)`, the same as `shapes.medium` but not bound to it.
So the Agenda's cards are visibly a little less rounded than the day sheet's cards and the Zmanim groups (compare `app_agenda_en_light.png` with `app_day_sheet_shabbat_expanded_en_light.png`). Proposal: use `shapes.medium` for every card (or decide that list-entry cards are 16dp and add that to the scale and DESIGN.md), and re-record the affected baselines. DESIGN.md currently says "Cards use `shapes.medium`".

## Note for the coordinator: two archived drafts share the id DRAFT-58

Not a draft. `backlog/archive/drafts/` already held `draft-58 - Far-apart-same-named-places-with-a-population-copied-from-a-namesake.md` before this task; archiving the Figma DRAFT-58 (`Promote the TASK-125.3 Figma page…`) adds a second file with the same id. Both are archived, so nothing lists them, but `backlog draft restore DRAFT-58` would be ambiguous. Probably from two branches filing drafts in parallel.
<!-- SECTION:DESCRIPTION:END -->
