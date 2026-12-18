---
id: TASK-119
title: >-
  Fast times: Tisha B'Av start uses elevation-adjusted sunset, and fast-time
  values are never asserted
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T05:50:06Z'
updated_date: '2026-12-18T08:17:09Z'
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
- [ ] #1 Tisha B'Av (incl. nidcheh) starts at the previous evening's sea-level sunset, like every other sunset in ZmanimRepository
- [ ] #2 Value tests for one minor fast (alot to tzeit) and Tisha B'Av, regular and nidcheh, for an elevated city (Jerusalem) and a sea-level city, against KosherJava's own values
- [ ] #3 Full gate passes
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
<!-- SECTION:NOTES:END -->
