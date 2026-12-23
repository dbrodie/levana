---
id: TASK-144
title: 'Today marker in the month grid: design alternatives to the filled circle'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T20:34:08Z'
updated_date: '2026-12-23T22:33:39Z'
field_updated_at:
  status: '2026-12-23T22:33:39.236Z'
  assignee: '2026-12-23T20:34:08.580Z'
  labels: '2026-12-23T22:17:15.741Z'
  content: '2026-12-23T22:33:39.236Z'
labels:
  - calendar
  - design
  - store-listing
dependencies: []
priority: medium
ordinal: 159000
workflow_history:
  - at: '2026-12-23T20:34:08Z'
    status: To Do
  - at: '2026-12-23T20:34:08Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T22:17:11Z'
    checked: {ac: [1, 2, 3]}
  - at: '2026-12-23T22:33:39Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner (2026-12-23): the filled circle behind today's day number (TASK-57.4.11, ui/calendar MonthGrid/DayCell, TODAY_MARKER_SIZE) is what makes the month grid look bad. In 0.4.7 today was a tinted box around the whole cell (compare app_calendar_en_light.png at v0.4.7 and master). Wanted: several alternative designs rendered for the owner to choose from, then the chosen one implemented.

Options to render at least (more if useful): A) back to a tinted cell for today (as 0.4.7) with the selected day as an outline; B) today's numbers (Gregorian and Hebrew) in primary colour and bold, no shape; C) a short bar or dot under today's number; D) a thin ring instead of a filled circle; E) a rounded tinted pill behind both numbers (Gregorian and Hebrew) of today's cell. Each must stay distinct from the selected-day outline, the Shabbat/Yom Tov warm tints and holiday themes, in light and dark, Gregorian and Hebrew month modes, and with both today and selection on the same day.

Process: render the options first (Roborazzi or scripts/dayinfo --render, EN light, HE dark, Hebrew month mode, a Shabbat today, today = selected) into an evidence folder, and bring them to the coordinator for the owner's choice. Implement only the chosen option, check it against specs/DESIGN.md and update DESIGN.md's rule for today if it changes. The widgets' today marker should follow if they share it (check).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 At least five alternatives rendered side by side in light and dark, presented to the owner
- [x] #2 The owner's chosen option is implemented in the month grid (and wherever the same marker is used), with DESIGN.md updated
- [x] #3 Baselines re-recorded and checked; the gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Phase 1 (alternatives, nothing committed in UI code):
1. Temporary switch in DayCell (CalendarScreen.kt): an enum of today-marker variants held in snapshot state, uncommitted.
2. Temporary loop in tools/DayInfoRender: for the month screen, shoot every variant with today = selected, then click the day before today and shoot every variant again.
3. scripts/dayinfo --batch over: EN light 2026-11-17 (weekday); HE dark 2026-11-17; Hebrew month mode EN light 2026-11-17; Hebrew month mode HE dark 2026-11-21 (Shabbat); EN light 2026-11-21 (Shabbat); Chanukah holiday theme 2026-12-08 EN light and HE dark.
4. Crop to the grid and build one contact sheet per variant in /tmp/task-144/options/; send paths and one-line descriptions to the coordinator; wait for the owner's choice.
Phase 2 (after the choice): implement the chosen variant in DayCell and wherever the same marker is used (check MonthWidget, Agenda date rail, walkthrough illustrations, date picker), update specs/DESIGN.md's today rule, re-record baselines, run the full gate with verifyRoborazziDebug, commit named files.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
2026-12-23 phase 1: 7 alternatives + current rendered via scripts/dayinfo --render (temporary uncommitted switch), sheets in /tmp/task-144/options/ (README.md lists options and cases). Sent to the coordinator; waiting for the owner's choice. Marker users found: DayCell (month grid + walkthrough), Agenda date rail (own filled circle), MonthWidget (already a primaryContainer tinted cell, not shared), Hebrew date picker (1dp ring).

2026-12-23: the owner chose option E (tinted pill behind both of today's numbers), on condition there is comfortable padding between the pill's edge and the text. Measured: a 393dp phone cell is about 52dp wide inside; today's two numbers take about 38-39dp (bold "10" 20.7dp + small "כ״ח" 17dp; Hebrew-month bold "י״א" 29dp + small "24" 10dp), so a pill that holds both with about 5dp of padding and stays clear of the outline doesn't fit on most days. Three variants rendered (/tmp/task-144/final/): 1 full-row pill reaching the cell edges (recommended), 2 a pill sized to both numbers that falls back to the main number alone, 3 a pill around the main number only. Sent to the coordinator; waiting for the choice.

2026-12-24 owner's choice (via the coordinator): option 2, a primaryContainer pill sized to both of today's numbers (3.5dp padding beside digits, 2dp beside the small Hebrew number whose box already holds ~3dp of side space, 1dp between the numbers). When both don't fit with that padding (most two-letter Hebrew-month days, large fonts), the pill holds the main number alone and today's small number is left out. Shown and rejected: 1 (full-row pill reaching the cell edges), 3 (pill around the main number only, small number outside), 4 (top fill of the cell, following its rounded top corners; owner: "looks pretty bad"). Renders: /tmp/task-144/final/ (1_fullrow_*, 2_hug_*, 3_mainonly_*, 4_topfill_*; _grid = 10 cases at phone size, _zoom = today's cell at 6x). Earlier phase-1 options: /tmp/task-144/options/.
Implemented in the month grid only (DayCell/TodayPill in ui/calendar/CalendarScreen.kt; the walkthrough's DayCell follows). The Agenda date rail, Month widget and Hebrew date picker are unchanged. The day number now has maxLines = 1 in every cell. specs/DESIGN.md: the primary role line and a new "Month cell" rule.
Verification on the commit's tree: recordRoborazziDebug --tests '*.screenshots.*' changed 32 baselines, all screens showing the month grid or day cells (app_calendar_*, day_cell_states_*, foldable/listdetail month, date picker over the month, day sheet peek over the month, walkthrough_welcome_hebrew_calendar_*); each old/new pair compared (/tmp/task-144/baselines/pairs/) against DESIGN.md: only today's marker changed, the picker baselines change only in the month behind the scrim. Gate: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug and :app:verifyRoborazziDebug pass (1499 tests, 0 failures, 9 skipped). Follow-ups in backlog/handover/TASK-144.md (Agenda consistency, today's small date left out in Hebrew-month mode, dayinfo --select/--density).

Store listing: the month grid's today marker changed from a filled circle to a pill around both numbers; store screenshots that show the month grid are out of date.

2026-12-24 rebased onto origin/master a05fec6c (TASK-143, TASK-145). 13 baselines conflicted (app_day_sheet_shabbat_peek_*, listdetail_month_fold8_* list_40/50/65, walkthrough_welcome_hebrew_calendar_*): re-recorded on the rebased code (recordRoborazziDebug --tests '*.screenshots.*'), which changed exactly those 13; the other baselines re-record unchanged. Each now shows both changes: pixel diff against master is only today's cell (the pill), against the pre-rebase commit only the day sheet or panel (TASK-145's single Shabbat card); triptychs in /tmp/task-144/rebase/triple_*.png. Gate on the rebased tree: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug and :app:verifyRoborazziDebug pass (1514 tests, 0 failures, 9 skipped).

CI run 51453004840 passed on master (1a063bf07e8637fe3023b0b542a1fc4fb579eb83).
<!-- SECTION:NOTES:END -->
