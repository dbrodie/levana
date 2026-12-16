---
id: TASK-101
title: >-
  Flaky TimeZoneChangeReminderTest: asserts before the time-zone rebuild
  finishes
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T05:49:16Z'
updated_date: '2026-12-16T21:51:00Z'
labels:
  - tests
  - flaky
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-2 (CI release gate). Now that CI gates releases on testDebugUnitTest, a flaky unit test can block a release (it can be re-run, but it costs a release run).

Observed: the local gate (assembleDebug testDebugUnitTest lintDebug) on branch task-2-ci-release-gate (no app or test changes vs master 1bef99f) failed once on 2026-12-16 in
TimeZoneChangeReminderTest.timeZoneBroadcastMovesDeviceZoneAlarmsAndKeepsNightfall (app/src/test/java/ninja/doskey/app/levana/notifications/TimeZoneChangeReminderTest.kt:227):
expected:<[2030-04-26 .. 2030-05-03]> (8 dates) but was:<[2030-04-26, 2030-04-28, 2030-04-29, 2030-04-27, 2030-04-30, 2030-05-01, 2030-05-02]> (7 dates, 05-03 missing).
Rerunning the class alone (--tests '*TimeZoneChangeReminderTest' --rerun) passed 3/3.

Likely cause: line 223 awaitUntil { morningTriggers()[friday] == sevenAm(friday, moscowZone) } waits only for Friday's morning alarm to move, then line 227 reads the whole 8-day window while the broadcast-triggered rebuild may still be scheduling the later dates. Under full-suite load the last date is not yet written.

Suggested fix: wait for the whole rebuild to finish (e.g. await the 8-date window / the last date in moscowZone, or await the rebuild worker/job) before asserting. Coordinate with TASK-69 (test-suite review), which is editing tests under app/src/test.
<!-- SECTION:DESCRIPTION:END -->
