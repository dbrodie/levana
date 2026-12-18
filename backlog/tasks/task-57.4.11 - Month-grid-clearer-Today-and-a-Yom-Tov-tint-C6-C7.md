---
id: TASK-57.4.11
title: 'Month grid: clearer Today, and a Yom Tov tint (C6, C7)'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:23:36Z'
updated_date: '2026-12-18T05:06:50Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 125000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 C6/C7 (owner 2026-12-17: separate task, possibly with parts of TASK-57.12 on colours/themes).
- C6: Today is only a 1dp primary outline; a selected Shabbat and an unselected today differ by a stroke. Make Today the strongest signal (e.g. filled primary circle behind the day number, M3 convention), Selected = container fill, Shabbat = warm tint.
- C7: Yom Tov has no tint of its own; give it a tint distinct from Shabbat that works across the holiday themes and Material You (TASK-57.19 colour roles). Times in the grid are handled by the C3 task, not here.
Design on a Figma task page first, owner accepts, then implement. Do after the C3 chips task (same file, CalendarScreen month cell). Check overlap with TASK-57.12 and say what belongs where.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Design accepted by the owner on a Figma task page
- [ ] #2 Today is distinguishable from Selected, Shabbat and Yom Tov in every combination, light/dark, holiday themes, EN+HE
- [ ] #3 Yom Tov days have their own tint distinct from Shabbat
- [ ] #4 Screenshots re-recorded; Figma updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Design: Figma task page 'TASK-57.4.11 — Today and Yom Tov' with the current cell states and 2-3 options covering today alone, today+selected, today on Shabbat / Yom Tov, selected Shabbat / Yom Tov; light, dark and one holiday theme.
2. Owner picks an option (AskUserQuestion); note what belongs here vs TASK-57.12.
3. Implement in CalendarScreen DayCell: add HebrewDay.isYomTov (KosherJava isYomTovAssurBemelacha, Israel/Diaspora aware) in CalendarRepository; Today/Selected/Shabbat/Yom Tov colours from M3 roles so holiday themes and Material You follow.
4. Re-record changed Roborazzi baselines, delete orphans; full gate incl. verifyRoborazziDebug.
5. Verify on one headless emulator (light/dark, EN/HE, holiday theme); evidence in /Users/daniel/.paseo/evidence/task-57.4.11/.
6. Update production Figma (Day cell component + month frames) to the accepted design; notes, handover file for TASK-57.12 overlap; store-listing label if store month screenshots change.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision 2026-12-18: Option C (warm holy days) from Figma page 'TASK-57.4.11 — Today and Yom Tov' (218:73). Today = filled primary circle behind the day number; Selected = 2dp primary outline that keeps the day's tint; Shabbat = light warm tint (tertiaryContainer ~30% over surface); Yom Tov = stronger warm tint (~75%). Shabbat and Yom Tov must stay distinguishable in dark and holiday themes; adjust strengths if needed and note it. Scope: cell colours and Today marker here; 11sp text floor, icon map and Figma hygiene stay in TASK-57.12.
<!-- SECTION:NOTES:END -->
