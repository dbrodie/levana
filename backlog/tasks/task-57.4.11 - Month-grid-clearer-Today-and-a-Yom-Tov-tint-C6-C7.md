---
id: TASK-57.4.11
title: 'Month grid: clearer Today, and a Yom Tov tint (C6, C7)'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:23:36Z'
updated_date: '2026-12-18T05:53:33Z'
labels:
  - design-review
  - store-listing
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
- [x] #1 Design accepted by the owner on a Figma task page
- [x] #2 Today is distinguishable from Selected, Shabbat and Yom Tov in every combination, light/dark, holiday themes, EN+HE
- [x] #3 Yom Tov days have their own tint distinct from Shabbat
- [x] #4 Screenshots re-recorded; Figma updated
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

Implementation (commits ea5af3c8, f2e340a7):
- HebrewDay.isYomTov (KosherJava isYomTovAssurBemelacha, Israel/Diaspora aware) set in CalendarRepository.
- dayCellTint() in ui/calendar/MonthGrid.kt: Shabbat = lerp(surface, tertiaryContainer, 0.30), Yom Tov = 0.75 (Yom Tov on Shabbat takes the Yom Tov tint). Strengths kept at the owner's 30/75: Shabbat vs weekday is CIE76 ΔE 7.0 light / 11.2 dark (the old grey Shabbat was 6.0 / 10.8) and Yom Tov vs Shabbat is 10.9 / 16.2. Holiday themes replace only the primary family, so the values are the same in every holiday theme. Material You uses the wallpaper's tertiary (checked on the device).
- DayCell: today = filled primary circle/pill (24sp tall, 1dp past the number, drawBehind with no layout change) with an onPrimary bold number; selected = 2dp primary outline drawn over the content, keeping the tint; the number starts 4dp in (was 3) and has a 22sp minimum width.
- Tests: ThemeContrastTest checks the text, today circle and outline on both tints in every scheme, plus the weekday/Shabbat/Yom Tov ΔE >= 6. New DayCellStatesScreenshotTest renders all 12 combinations (weekday/Shabbat/Yom Tov x plain/today/selected/both) in light, dark and Rosh Hashanah light+dark, EN Gregorian and HE Hebrew mode.
- Baselines: 43 month-grid baselines re-recorded (calendar, day-sheet peek, drawer, foldable, list-detail, picker over the grid, six-row) plus 2 new ones; no orphans (checkScreenshotBaselines passed).

Verification (tested commit f2e340a7):
- Gate: assembleDebug, testDebugUnitTest, lintDebug and verifyRoborazziDebug pass.
- Emulator (one headless Levana_Agent_Template_API_36_1, stopped afterwards), on builds of this branch. The device builds had top padding 6dp; the final commit reverts it to 5dp after the six-row test clipped chips. The screenshot matrix covers the final value. Checked: EN light December (today Friday 18 Dec, selected and today), September with Rosh Hashanah (incl. on Shabbat), Yom Kippur and Sukkot tinted and selected Sukkot keeping its tint, EN dark, HE dark Gregorian, HE dark Hebrew mode (pill around ח׳), and EN dark with Material You. The emulator auto-detected Israel, so the second day of Sukkot is Chol HaMoed and untinted, as expected.
- Evidence: /Users/daniel/.paseo/evidence/task-57.4.11/ (figma-options.png, device-*.png, crop-*.png).
- Limitations: the holiday theme was checked in the Robolectric matrix (Rosh Hashanah light/dark) and by the contrast test (all themes), not on the device. Today on Shabbat/Yom Tov was checked only in the matrix, since the device date is a weekday.

Figma: task page 'TASK-57.4.11 — Today and Yom Tov' (218:73), with option C marked accepted and the refinements noted. Components: Day cell 7:46 restyled, new State=Yom Tov, variables color/dayCell/shabbat and color/dayCell/yomTov. Screens Light/Dark/Hebrew: 50 Shemini Atzeret / Simchat Torah cells switched to Yom Tov.

Store listing: the month grid in the store screenshots (gregorian-month, hebrew-months) changes: today circle, warm Shabbat tint and the outline selection. The coordinator re-renders them at release.

Handover: backlog/handover/TASK-57.4.11.md has the TASK-57.12 overlap and one proposed draft (month widget styling).

CI run 50234906658 passed on master (c0230091514edb36157a79f345547ee877635ddb).
<!-- SECTION:NOTES:END -->
