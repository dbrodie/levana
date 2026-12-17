---
id: TASK-57.4.8
title: Check six-row months on small screens (C9)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:52Z'
updated_date: '2026-12-17T20:01:39Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 122000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 C9 (owner 2026-12-17): check whether a six-row month (e.g. a 31-day month starting on Saturday, or a 30-day month starting Friday/Saturday) actually squeezes the month grid with the bottom sheet collapsed, on a small phone and in both languages. If it's a real problem, propose how to solve it (owner decides) before changing code.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Six-row months checked on a small screen (EN+HE) with evidence
- [x] #2 If there is a problem: a proposed solution recorded for the owner; otherwise recorded as fine
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Read the grid layout (CalendarScreen.kt month grids, CalendarDaySheet.kt peek + ScrollingGrid) and estimate cell height needs.
2. Robolectric/Roborazzi investigation test (SixRowMonthScreenshotTest, test code only): pages to the next six-row month in Gregorian and Hebrew modes, personal events on every day for chips, 360x640dp and the 393x851dp baseline phone, font scale 1.0 / 1.3 (CellMaxFontScale) / 2.0, EN light + HE dark; prints cell/chip bounds and sheet top; images to /Users/daniel/.paseo/evidence/task-57.4.8/.
3. Cross-check on a 360x640dp emulator with real system bars (android-debug skill).
4. Record findings; if cramped, propose 1-2 fixes for the owner; note TASK-57.4.10 chip times. No app code changes.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Result: a real problem on small phones (owner decides the fix)

Tested at commit 0b896a35 (no app code changed). Robolectric/Roborazzi renders of the real MainActivity, sheet collapsed (peek), pager moved to the next six-row month: **January 2027** (Gregorian mode, starts Friday) and **Shevat 5787** (Hebrew mode, 1 Shevat = Sat 9 Jan 2027). A yearly personal event on every Hebrew date, so every cell has a chip, and Fri/Sat/holidays have two. Sizes: 360x640dp and the 393x851dp baseline phone; font scale 1.0, 1.3 (CellMaxFontScale) and 2.0; EN light and HE dark. 24 runs, all rendered.

Evidence: `/Users/daniel/.paseo/evidence/task-57.4.8/robolectric/` (`six_row_{gregorian,hebrew}_{small,baseline}_x{1.0,1.3,2.0}_{en_light,he_dark}.png`, plus `six_row_report.txt` with each cell's and chip's bounds in dp). The test that produced them is `/Users/daniel/.paseo/evidence/task-57.4.8/SixRowMonthScreenshotTest.kt`. Run it with `:app:recordRoborazziDebug --tests '*SixRowMonthScreenshotTest*' -Plevana.audit.dir=<dir>`. It isn't committed: it has no assertions and adds 24 Robolectric runs.

### Findings
- **360x640, scale 1.0: chips are clipped.** Six rows get 50dp each: the grid floor is ScrollingGrid's 320dp, and the free space is 339dp. A cell needs about 5 + 21–24 (day number) + 2 x 13 (chips) = 52–55dp, plus 2dp of cell padding. The second chip gets what's left:
  - Hebrew mode: 6–7dp in EN and 3–4dp in HE, out of an 11dp line. In HE it's just a colored sliver with no readable text (`six_row_hebrew_small_x1.0_he_dark.png`).
  - Gregorian mode, HE: 6–7dp, text cut (`six_row_gregorian_small_x1.0_he_dark.png`).
  - Gregorian mode, EN: 9–10dp, slightly cut.
  - Hebrew mode is worse because its primary Hebrew-letter number line is 24dp, not 21. HE is worse because Hebrew chip text has a 13dp line, not 10.
  - Day numbers are never clipped.
  - Five-row months at this size get about 64dp rows and fit.
- **360x640, scale 1.3: the grid scrolls under the sheet.** The floor becomes 416dp (320 x scale) against about 309dp available. Rows are 62dp and only about 4.3 rows show above the peek. Rows 5–6 need a grid scroll, with no visible cue (`six_row_gregorian_small_x1.3_en_light.png`). In Hebrew mode the second chips still come out 1–3dp short.
- **Scale 2.0 (both sizes): only part of the month shows.** Text is capped at 1.3, the floor is 640dp and the peek grows to about 285dp. The small phone shows about 2 rows; the baseline phone loses the 6th row under the sheet. Cells are about 100dp, so nothing is clipped inside a cell. This happens for any month, not only six-row ones, and the header title truncates too ("January …").
- **393x851 baseline phone, scale 1.0 and 1.3: fine.** Rows are about 85dp (1.0) and 80dp (1.3), and both chips are whole in EN and HE in both modes (`six_row_hebrew_baseline_x1.0_he_dark.png`).
- **Limitation:** Robolectric draws no system bars. On a real 360x640 phone the status bar and navigation bar take another ~40–70dp. The grid is then below its 320dp floor even at 1.0, so it also scrolls and the 6th row sits partly under the peek. The rows stay at about 50dp, so the chips clip the same way.
- **Emulator:** I started an emulator for a real-insets check, then stopped it before testing. The host was deep in swap (24 GB used) and the Robolectric JVM stalled, so there's no emulator evidence.

### This will get worse with parallel work
- TASK-57.4.10 (in progress) puts the candle-lighting time on Fridays, Havdalah on Shabbat and event names in the chips. Shabbat will then almost always have two chips (parasha + Havdalah), so the clipped second chip shows up every week, not only on event days.
- The chips stay one line each, so a chip's height doesn't change. If 57.4.10 adds a glyph taller than the text, or a second line, the chips need more height.
- TASK-57.12 plans an 11sp chip text floor (now 9sp/11sp line). That makes each chip about 16dp, so two chips need about 62dp per cell. At that size, small-phone six-row months clip even at scale 1.0 in Gregorian EN.

### Proposed fixes (owner to choose)
1. **Show only the chips that fit (recommended, simplest).** DayCell measures its height (BoxWithConstraints) and shows as many chips as fit whole, by the existing priority: 2, 1 or 0. The grid, peek and scrolling stay as they are. Nothing is ever half-drawn. On a small phone in a six-row month, cells show one chip, and the rest stays in the day sheet and the content description. This adapts on its own to whatever 57.4.10/57.12 do to chip height.
2. **Minimum row height, with the grid scrolling.** ScrollingGrid's floor is a fixed 320dp today. Make it depend on the row count instead: header + rows x min cell height, about 58dp x the capped scale with today's chips. A six-row month then keeps both chips and the grid scrolls when it doesn't fit above the peek. On a 360x640 phone, about half of the 6th row sits under the peek until you scroll, as already happens at scale 1.3. If that's too hidden, the peek could shrink for six-row months; it's 185dp now, and about 160dp would show the 6th row at scale 1.0 without bars, but not with real system bars.

Fix 1 is enough on its own. Fix 2 keeps both chips but trades that for scrolling.

Separately, at scale 2.0 the small phone shows only about 2 grid rows. That is the general large-font layout, not a six-row problem. It's out of scope here, but the owner may want a follow-up.

CI run 50142723263 passed on master (b062bfc7f59967ab69d8782ba4213fa16eb81ea1).

Owner decision 2026-12-17: option 2 (minimum row height + scroll) -> TASK-57.4.12.
<!-- SECTION:NOTES:END -->
