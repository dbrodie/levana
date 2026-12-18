---
id: TASK-116
title: >-
  Month grid: device-event titles in cells use the provider's start order, not
  the agenda's
status: Done
assignee:
  - '@claude'
created_date: '2026-12-18T06:33:36Z'
updated_date: '2026-12-18T08:57:30Z'
labels:
  - calendar
  - month-grid
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-113. `CalendarViewModel` (around line 289) fills `systemEventTitles` and `systemEventColors` for each month cell from `SystemCalendarRepository.getEventsForDateRange`, which lists events in `CalendarContract.Instances.BEGIN` (UTC epoch) order. TASK-113 made the Agenda and the day sheet list device events all-day first, then by time, with a timed event's later days at midnight (`SystemCalendarEvent.inDayOrder(date)`). The month cell can still show a different order. Example (Asia/Jerusalem): Fri 22:00 → Sat 06:00 "Night shift", Sat 00:30 "Early walk", an all-day Sat "Trip". The provider order for Saturday is Night shift, Early walk, Trip; the Agenda and sheet show Trip, Night shift, Early walk. All-day events are stored at UTC midnight, so east of UTC they can also sort after early local timed events. Not checked on a device whether the expanded month cells show enough titles for this to be visible. Proposal: apply `deviceEvents.inDayOrder(date)` in `CalendarViewModel` too (small change; may re-record month-grid baselines).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Month-grid cells list device events in the same order as the Agenda and day sheet (SystemCalendarEvent.inDayOrder), with a unit test
- [x] #2 Full gate passes; changed baselines re-recorded
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. CalendarViewModel.markDays: order each cell's device events with `inDayOrder(date)` once, and derive both systemEventTitles and systemEventColors (distinct, MAX_DOTS) from that ordered list.
2. Add a Robolectric test (fake calendar provider, production Koin graph, zone Asia/Jerusalem) with the task's example: Fri 22:00-Sat 06:00 Night shift, Sat 00:30 Early walk, all-day Sat Trip; the Saturday cell lists Trip, Night shift, Early walk and its dot colours follow the same order.
3. Re-record changed Roborazzi baselines, delete orphans; run assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug. No emulator run (host memory tight, emulators in use by other agents).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-18: do it (consistency with Agenda and day sheet).

Task agent, 2026-12-18. Tested commit 55eea84d.
- Change: `CalendarViewModel.markDays` orders each cell's device events with `inDayOrder(date)`; `systemEventTitles` and `systemEventColors` (distinct, MAX_DOTS) both come from the ordered list.
- Test: `MonthCellDeviceEventOrderTest` (Robolectric, production Koin graph, fake calendar provider, zone Asia/Jerusalem). Fri 8 Jan 2027 22:00 to Sat 06:00 "Night shift", Sat 00:30 "Early walk", all-day Sat "Trip", in provider BEGIN order. Saturday's cell lists Trip, Night shift, Early walk, and the dot colours follow the same order; Friday lists Night shift. With the fix reverted the test fails: expected [Trip, Night shift, Early walk] but was [Night shift, Early walk, Trip].
- Baselines: `recordRoborazziDebug` changed none of the 254 baselines and left no orphans (screenshot tests build cell state directly, not through the ViewModel).
- Gate: `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` BUILD SUCCESSFUL; 1250 tests, 0 failures, 0 errors, 8 skipped.
- No emulator run, by coordinator instruction: host memory is tight and other agents are using the emulators. Not checked on a device whether expanded month cells show enough titles for the order to be visible.
- No discoveries, so no handover file.

CI run 50260483685 passed on master (caa981f526b5e47f28f9683045e309fe8d9757ff).
<!-- SECTION:NOTES:END -->
