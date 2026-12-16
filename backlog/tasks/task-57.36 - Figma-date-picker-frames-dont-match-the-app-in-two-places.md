---
id: TASK-57.36
title: 'Figma: date picker frames don''t match the app in two places'
status: Done
assignee:
  - '@claude'
created_date: '2026-11-12T22:12:00Z'
updated_date: '2026-12-16T07:08:35Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57
priority: low
type: chore
ordinal: 108000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Two mismatches between the Figma date picker frames and the app, found in TASK-57.14 and TASK-57.28:
- The Gregorian-led October 2026 frames show no holiday dot on 23 Tishrei (4 Oct). That is correct for Israel, but the app defaults to the Diaspora, where Simchat Torah is that day and the app shows a dot. Decide which location the frames represent and make them consistent (label the frame, or add the dot).
- The Hebrew (RTL) Hebrew-led picker frame (node 44:2712) has the "Gregorian" segment ticked while it shows the Hebrew-led grid. The selected segment should match the grid shown.
Figma file: see specs/FIGMA.md. Figma-only; no code change.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The October picker frames state or match the location they represent (Israel or Diaspora)
- [x] #2 The Hebrew-led RTL picker frame shows the Hebrew segment selected
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Read the app's Israel/Diaspora setting (IsraelMode, resolveIsInIsrael) and the picker's dot logic (DatePickerViewModel, HebrewDatePickerDialog, HolidayMapper, holidayCategoryColor); check the Roborazzi picker_* baselines.
2. Inventory every picker frame on the Light, Dark and Hebrew (RTL) pages: which show October 2026, which segment is ticked.
3. Before screenshots to /Users/daniel/.paseo/evidence/task-57.36/before.
4. October frames: match the app default (Diaspora): set Holiday=true on the 4 Oct day cell, show the Simchat Torah chip on 4 Oct in the calendar behind the dialog, label the frame name 'Diaspora'.
5. 44:2712: set the Hebrew segment Selected=true, Gregorian Selected=false (component variants, no detaching).
6. After screenshots to .../after; notes, AC, handover for out-of-scope findings.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Decision: Diaspora
The app's Israel / Diaspora setting defaults to Auto (SettingsState.israelMode = IsraelMode.AUTO); resolveIsInIsrael (device/DeviceContext.kt) makes Auto mean Israel only when the device time zone has Asia/Jerusalem rules, and never looks at the selected city. So outside Israel, a typical user gets the Diaspora calendar by default. The picker gets its dots from CalendarRepository with prefs.isInIsrael (DatePickerViewModel). In the Diaspora, 23 Tishrei (Sun 4 Oct 2026) is Simchat Torah: HolidayMapper puts it in TORAH, so it gets a dot in holidayCategoryColor TORAH = colorScheme.primary, the same as Shemini Atzeret on 3 Oct. The October frames now show that and say "Diaspora" in their names.

## Figma changes (file E1IFrxKcldXbXnvXy5Nzhd)
- Light 28:1752, renamed "Date picker / Go to date — Gregorian-led (from calendar header) — Diaspora": 4 Oct picker day cell 28:1896 Holiday=true (its dot is bound to VariableID:4:5 primary, like 3 Oct); background month cell Day 4 28:1777 Show bar 1=true with Label "Simchat Torah" (Tone Primary, like Shemini Atzeret on Day 3).
- Dark 37:786, renamed "... — Diaspora (Dark)": picker cell 37:904 Holiday=true (dot bound to 4:5); background Day 4 37:811 bar 1 "Simchat Torah".
- Hebrew (RTL) 44:2712: segment I44:2737;42:484 (עברי, Position=Start) Selected=true; I44:2737;42:485 (לועזי) Selected=false. This now matches the Roborazzi baseline picker_hebrew_led_he_dark.png, where עברי is ticked.
- All of these are component property/variant changes on existing instances; nothing was detached and no fills are hardcoded.

## Other picker frames checked (no change needed)
- Light 28:2059 and 28:2312, Dark 37:976 and 37:1112 (Hebrew-led day and year grids): Hebrew is ticked, which is correct.
- Light 28:1752 and Dark 37:786 (Gregorian-led): Gregorian is ticked, which is correct.
- The Hebrew (RTL) page has only one picker frame (44:2712). It shows Cheshvan 5787, where Israel and the Diaspora are the same, so it needs no location label.

## Evidence
/Users/daniel/.paseo/evidence/task-57.36/before/ (light_28-1752, dark_37-786, hebrew_44-2712, plus the unchanged light_28-2059 and light_28-2312) and /Users/daniel/.paseo/evidence/task-57.36/after/ (light_28-1752_go-to-date_oct_diaspora.png, dark_37-786_go-to-date_oct_diaspora.png, hebrew_44-2712_hebrew-led_hebrew-selected.png). Screenshots taken with the Figma MCP get_screenshot on 2026-12-16.

## Limitations
- This is a Figma-only change, so there is no app build or emulator check. The Roborazzi picker baselines show November 2026 (TODAY = 7 Kislev), not October. They confirm the segment state and the dot style, but not 4 Oct itself.
- The location label is in the frame name only. There is no visible caption on the canvas, matching how the neighbouring frames are named.
- The other October 2026 month frames (calendar, day sheet and drawer backgrounds on all three pages) also have no Simchat Torah chip on 4 Oct. That is out of scope here and is proposed in backlog/handover/TASK-57.36.md.

2026-12-16 coordinator: merged; handover draft filed as DRAFT-14 (October 2026 month frames miss the Simchat Torah chip). Figma changes verified from the after screenshots.
<!-- SECTION:NOTES:END -->
