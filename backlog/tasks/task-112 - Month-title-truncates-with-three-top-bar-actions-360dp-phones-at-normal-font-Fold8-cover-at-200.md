---
id: TASK-112
title: >-
  Month title truncates with three top-bar actions (360dp phones at normal font;
  Fold8 cover at 200%)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T22:51:27Z'
updated_date: '2026-12-17T23:03:10Z'
labels:
  - design-review
  - foldable
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
With three top-bar actions on Month and Agenda (TASK-57.4.4: Search, Today, Add event), the month title has about 48dp less room. At 200% font scale on the Galaxy Z Fold8 cover display the Gregorian title truncates to "November 20…" (baseline `app/src/test/screenshots/foldable_font200_calendar_fold8_cover_en_light.png`); with the previous two actions "November 2026" just fitted, so this is a regression of this change at that extreme. At normal font scale on phones and the cover display the title fits. Proposal: cap the title's font scale like the grid's (`CappedFontScale`), or move Search into an overflow below a width threshold. Originating task: TASK-57.4.4.
Update (coordinator, at merge): this also happens at normal font size on a 360dp-wide phone. The Gregorian title reads "January 20…" in `app/src/test/screenshots/six_row_small_gregorian_en_light.png` (TASK-57.4.12's 360×640 test). So it affects common small phones, not only the 200% font extreme.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 On narrow screens (incl. 360dp phones at normal font) the Month/Agenda title is not truncated; Search and Add move into a ⋮ overflow menu, Today stays visible
- [ ] #2 Wide screens keep Search, Today and Add in the bar
- [ ] #3 Fold8 cover at 200% font: title not truncated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Shared CalendarTopBar composable (ui/calendar/CalendarTopBarActions.kt) for the Month and Agenda title row, so both stay identical.
2. Fit rule: measure (TextMeasurer, titleLarge Medium, current density and font scale) the widest month title of the current calendar mode and year (all 12 Gregorian months, or all Hebrew months incl. Adar I/II) and compare with the width left beside drawer, dropdown arrow and three 48dp actions. If it does not fit, compact mode: Today + ⋮ (More options) whose DropdownMenu holds Search and Add event (text + icon). Using the widest title keeps the bar stable while paging months.
3. Strings: calendar_more_options EN/HE; menu items reuse agenda_search and design_add_event.
4. Tests: unit test for title list; Robolectric test that 360dp shows ⋮ with Search/Add in the menu and 840dp shows all three; update tests that click Search/Add on narrow sizes.
5. Re-record changed Roborazzi baselines, delete orphans; full gate incl. verifyRoborazziDebug.
6. Figma: narrow variant of the calendar month header component + menu, update affected frames briefly.
7. Emulator check (one headless emulator), evidence in /Users/daniel/.paseo/evidence/task-112/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision (2026-12-18): on narrow screens move Search and Add (+) into a ⋮ overflow menu in the Month and Agenda top bar; Today stays in the bar. Wide screens keep all three in the bar.
<!-- SECTION:NOTES:END -->
