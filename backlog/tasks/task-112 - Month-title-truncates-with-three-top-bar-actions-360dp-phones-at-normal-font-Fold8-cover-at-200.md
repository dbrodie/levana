---
id: TASK-112
title: >-
  Month title truncates with three top-bar actions (360dp phones at normal font;
  Fold8 cover at 200%)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T22:51:27Z'
updated_date: '2026-12-18T05:32:19Z'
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
- [x] #1 On narrow screens (incl. 360dp phones at normal font) the Month/Agenda title is not truncated; Search and Add move into a ⋮ overflow menu, Today stays visible
- [x] #2 Wide screens keep Search, Today and Add in the bar
- [x] #3 Fold8 cover at 200% font: title not truncated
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

Fit rule (TASK-112): CalendarTopBar (ui/calendar/CalendarTopBarActions.kt), shared by Month and Agenda, measures every month title of the shown year in the leading calendar (12 Gregorian months, or all 14 Hebrew month names incl. Adar I/II) with TextMeasurer at the current density and font scale (titleLarge Medium). If widest title + 232dp (row padding 8, drawer 48, title padding 8, dropdown arrow 24, three 48dp actions) > bar width, the bar is compact: Today + ⋮ "More options" (calendar_more_options, EN/HE); the DropdownMenu holds Search and Add event with leading icons (contentDescription null, the item text is the label). Using the widest title keeps the bar the same while paging months. Measured: "September 2026" is 164dp at 1x, so English Gregorian is compact up to 395dp (360dp and 393dp phones) and full from about 396dp (411dp emulator, 432dp store phone, Fold8 cover 475dp, inner displays). Hebrew-calendar titles and Hebrew-UI Hebrew-calendar titles are shorter, so 393dp keeps the full bar there (app_calendar_hebrew_mode_en_light). Fold8 cover at 200%: compact, "November 2026" whole. Month title row now has the Agenda's 48dp min tap height (1px arrow shift in wide baselines).

Tested commit 0e2fa79e. Gate: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug: BUILD SUCCESSFUL. New CalendarTopBarTest (360dp compact + menu items click through; 432dp and 393dp Hebrew-calendar titles full bar; Fold8 cover 475dp at 200% compact, title not ellipsized; RTL menu at the left edge) and CalendarHeaderFormatterTest monthTitles. Tests that tapped Search/Add directly use ScreenshotHarness.clickTopBarAction (bar or menu). 33 baselines re-recorded (narrow: six_row_small_*, app_* EN at 393dp, foldable_font200_*; wide ones: 1px dropdown-arrow shift). No orphans or new baselines.

Emulator (Levana_Agent_Template_API_36_1, headless, one instance, stopped afterwards): 411dp (density 420) full bar Search/Today/Add; 360dp (wm density 480) Today + More options; menu shows Search and Add event with icons; Add event opened the editor, Search opened search; Hebrew UI (app locale iw) Month and Agenda: ⋮ at the left edge, Today to its right, menu items right-aligned with icons on the right. No fatal errors in logcat. Evidence: /Users/daniel/.paseo/evidence/task-112/emulator/ (PNG + UI XML). Limitation: the host was heavily loaded (System UI ANR dialog on boot, dismissed with Wait); 200% font checked in Robolectric only.

Figma: Calendar month header (40:502) has a new Width variant (Regular/Compact; Compact hides Search and shows ⋮ as Action 3), described in the component; page "TASK-112 — Narrow top bar: Search and Add in ⋮ menu" (219:1204) shows 360dp EN and HE frames with the menu open (local building block: menu items with leading icons). Screens frames are 412dp wide, so they keep Width=Regular, unchanged.

Store listing: no change. The store phone is 432dp, so the full bar stays (covered by CalendarTopBarTest); store text and walkthrough don't mention icon placement. No store-listing label.

Handover: backlog/handover/TASK-112.md has 2 drafts (title still truncates at 200% on Fold8 Ultra cover / long months on Fold8 cover; subtitle truncation at 200% on covers, pre-existing).

CI run 50232151620 passed on master (bb7a556a4c75a081451c2a2e7d5a0b06eb763dab).
<!-- SECTION:NOTES:END -->
