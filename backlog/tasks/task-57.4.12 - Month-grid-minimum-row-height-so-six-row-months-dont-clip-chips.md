---
id: TASK-57.4.12
title: 'Month grid: minimum row height so six-row months don''t clip chips'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T20:01:38Z'
updated_date: '2026-12-17T20:27:22Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 127000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4.8 (C9). Owner decision 2026-12-17: option 2, minimum row height with the grid scrolling. On a 360×640dp phone six-row months give ~50dp rows and clip the second chip (Hebrew mode in Hebrew shows only a sliver); with TASK-57.4.10's Havdalah chip most Shabbats have two chips. Set the grid's minimum height from the number of rows (~58dp per row, enough for the day number and two chips at the current chip size) instead of the fixed 320dp; when the space is smaller, the grid scrolls (make it discoverable, e.g. the sixth row partly visible above the sheet). Normal phones must look unchanged. Evidence and renders: /Users/daniel/.paseo/evidence/task-57.4.8/ (incl. SixRowMonthScreenshotTest.kt). Also consider the side finding that the minimum height scales with the full font size although cell text is capped at 1.3 (DRAFT-41) only if it's the same code; otherwise leave it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 On a 360×640dp phone, six-row months show both chips whole in every cell, EN+HE, Gregorian and Hebrew modes; the grid scrolls when needed
- [x] #2 Five-row months and normal-size phones look unchanged (baselines)
- [x] #3 A six-row small-phone screenshot test guards it
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Give the month grid page (which knows its row count) a minimum row height: weekday header (28dp) + rows x 58dp, enough for the day number and two chips at font scale 1.
2. When the page is taller than that (normal phones, five-row months on small phones) keep today's weighted rows unchanged; otherwise fixed 58dp rows in a vertical scroll, so the 6th row shows partly above the peek until scrolled.
3. Merge the identical Gregorian/Hebrew grid bodies into one MonthGrid. Leave ScrollingGrid's 320dp x font-scale floor as is (DRAFT-41 archived by the owner: no large-font changes).
4. Guard: SixRowMonthScreenshotTest at 360x640, scale 1.0, Gregorian+Hebrew modes, EN light + HE dark (4 captures), asserting every chip is whole and every cell scrolls above the sheet.
5. Gate + verifyRoborazziDebug; re-record only legitimately changed baselines. Check Figma for a six-row production frame.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Result
Tested at commit 744b41ab.

- `MonthGrid` (CalendarScreen.kt) replaces GregorianMonthGrid/HebrewMonthGrid (identical but for the mode flag). If the page height >= 28dp header + rows x 58dp, rows are weighted exactly as before; otherwise each row is 58dp and the page scrolls vertically.
- CalendarDaySheet.kt is unchanged: ScrollingGrid's 320dp x font-scale floor stays (DRAFT-41 archived by the owner). At 1.3 on a 360x640 phone that floor (416dp) already gives 64dp rows, so the inner grid doesn't scroll. Only between about 1.05x and 1.25x on small phones do both scroll (the inner grid first, then the outer one); Compose's nested scrolling handles that.
- The minimum doesn't scale with font size (normal font sizes only, per the coordinator note).

## Verification
- New `SixRowMonthScreenshotTest` (360x640dp, scale 1.0, January 2027 in Gregorian mode and Shevat 5787 in Hebrew mode, a personal event on every day, EN light + HE dark): all 4 pass. Each cell is scrolled into view, ends above the collapsed sheet, and every chip has its full 11dp line inside the cell.
- Guard check: with MIN_ROW_HEIGHT temporarily set to 0dp (the old layout), all 4 fail with clipped chips (e.g. Vaera, Havdalah 5:37, E11.7). Restored afterwards.
- Renders: /Users/daniel/.paseo/evidence/task-57.4.12/six_row_small_*.png. Both chips are whole, and the 6th row's day number shows above the peek as the scroll cue.
- Gate `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug`: BUILD SUCCESSFUL (gate.log). `:app:verifyRoborazziDebug`: BUILD SUCCESSFUL (verify.log). No existing baseline changed, so normal phones, foldables, five-row months and font-200% are pixel-identical.
- Figma: no production Month frame shows a six-row month. All Month grids on Screens — Light are 5 weeks at 412dp; the only six-row grids are date-picker frames. No Figma change.
- Limitations: Robolectric only, with no system bars and no emulator (host memory). On a real 360x640 phone, the bars take ~40-70dp more, so the grid scrolls further but rows stay 58dp. Not checked at font scales between 1.0 and 1.3 on a small phone.

CI run 50148773192 passed on master (b103a45fe318f12f0d5846cdf269892689d2290b).
<!-- SECTION:NOTES:END -->
