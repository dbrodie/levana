---
id: TASK-119
title: >-
  Fast times: Tisha B'Av start uses elevation-adjusted sunset, and fast-time
  values are never asserted
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T05:50:06Z'
updated_date: '2026-12-18T08:45:42Z'
labels:
  - bug
  - test
  - halachic
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-69 (test-suite review).

ZmanimRepository.getFastTimes (app/src/main/java/ninja/doskey/app/levana/data/ZmanimRepository.kt, Tisha B'Av branch ~line 247) starts Tisha B'Av at `prevCzc.sunset`, the elevation-adjusted sunset, while every other sunset in the repository uses `seaLevelSunset` since db0a503 (ZmanimRepositoryTest's sea-level test). For an elevated location (Jerusalem, 754 m) the fast would start a little later than the sunset the app shows elsewhere.

No test asserts fast-time values: data/ tests only check null at the pole (ZmanimHighLatitudeTest) and non-null in Jerusalem. Nothing checks Tisha B'Av starting at the previous day's sunset, or minor fasts running alot to tzeit.

To do: decide the intended sunset (owner/halachic call), fix if needed, and add value tests for one minor fast and Tisha B'Av (incl. Tisha B'Av nidcheh) for an elevated and a sea-level city.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Tisha B'Av (incl. nidcheh) starts at the previous evening's sea-level sunset, like every other sunset in ZmanimRepository
- [x] #2 Value tests for one minor fast (alot to tzeit) and Tisha B'Av, regular and nidcheh, for an elevated city (Jerusalem) and a sea-level city, against KosherJava's own values
- [x] #3 Full gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. ZmanimRepository.getFastTimes: Tisha B'Av (incl. nidcheh) starts at the previous day's seaLevelSunset instead of the elevation-adjusted sunset.
2. Add value tests to ZmanimRepositoryTest. Expected values come from KosherJava's ComplexZmanimCalendar with the same settings (alosHashachar, tzais, seaLevelSunset), compared to the minute: a minor fast (17 Tammuz 2026) from alot to tzeit; Tisha B'Av 2026 (regular); a nidcheh year in 2026-2035 (9 Av on Shabbat, fast on Sunday 10 Av), found and checked in the test. Each for Jerusalem (754 m) and a sea-level city (Tel Aviv). Also check that Jerusalem's Tisha B'Av start equals getZmanim's Shkia on the previous day, and differs from the elevation-adjusted sunset.
3. Check other consumers: only DailyNotificationWorker.handleFasts calls getFastTimes. Agenda, the day sheet and the widgets show no fast start time, so nothing else needs to change.
4. Full gate: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug. No emulator, because nothing visible changes except the notification time, which the unit tests cover.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision (2026-12-18): consistency for now. Tisha B'Av starts at the same sea-level sunset the app uses everywhere else.

Tested commit dd1e5208 (macOS, no emulator).
- Fix: getFastTimes takes the Tisha B'Av start (also nidcheh) from the previous day's seaLevelSunset, the same value getZmanim shows as Shkia.
- Tests (ZmanimRepositoryTest, 4 new): 17 Tammuz 2026-07-02, alot to tzeit; Tisha B'Av 2026-07-23; nidcheh 2029-07-22 (9 Av 5789 is Shabbat, fast on Sunday 10 Av; 2032-07-18 is the other nidcheh in 2026-2035). Each runs for Jerusalem (754 m) and Tel Aviv (0 m). Expected values come from ComplexZmanimCalendar directly (alosHashachar, tzais, seaLevelSunset), compared to the minute. A further test checks that Jerusalem's start equals the previous day's Shkia from getZmanim and is not the elevation-adjusted sunset. A guard test confirms that the dates are the intended fasts.
- Regression check: with the old prevCzc.sunset, both Jerusalem Tisha B'Av tests fail (2026-07-22 start: expected 19:42, got 19:47). With the fix, they pass.
- Other consumers: only DailyNotificationWorker.handleFasts calls getFastTimes. Agenda, the day sheet and the widgets show fast names but no start times. No other fast start is computed anywhere else in main.
- Gate: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug, BUILD SUCCESSFUL. 1253 tests: 0 failures, 0 errors, 8 skipped (as before).
- No emulator run: nothing on screen changes, and the only user-facing effect is the time in the Tisha B'Av notification, which the unit tests cover.
- Handover: backlog/handover/TASK-119.md has one proposed draft (the fast notification doesn't say that Tisha B'Av begins this evening).

CI run 50258626655 passed on master (1e2cfe1c, which contains the fix 91b34c8f). The merge commit was flattened by a concurrent close; merge steps done in 1e2cfe1c.
<!-- SECTION:NOTES:END -->
