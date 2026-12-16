---
id: TASK-101
title: >-
  Flaky TimeZoneChangeReminderTest: asserts before the time-zone rebuild
  finishes
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T05:49:16Z'
updated_date: '2026-12-16T22:51:25Z'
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

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Check the current time-change path: TimeChangeReceiver -> DeviceClockChanged.handle runs rebuild() inside goAsync and finish()es after it; TASK-69 moved the broadcast case into VerifyTimeZoneCrossingTest, whose broadcast() waits on the PendingResult future. So the original race is gone; leave that test as is.
2. Sibling notification tests that wait on part of a rebuild by polling or sleeping:
   - VerifyReschedulingEndToEndTest: setUp's settle() sleep and the rapid-toggle 'final state' check (awaitCondition, then 600 ms sleep, then assert) can read an intermediate rebuild under load. Wrap the test's observer lambda to record the settings it finished rebuilding, and add awaitSettled() that waits until no rebuild is running and the last one covered the persisted settings; use it in place of settle().
   - PersonalEventReminderAlarmsTest.startProcess: waits for the alarm count (already met on the second start), then 100 ms, then cancels, so the second start's rebuild may never run. Wait on a CompletableDeferred completed by the process-start rebuild instead.
3. Keep every assertion. Run the gate + verifyRoborazziDebug and 20 reruns of the affected classes under full-suite load; record evidence in /Users/daniel/.paseo/evidence/task-101/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit: a1084652 (test changes only; this notes commit follows it).

Findings:
- The race no longer exists in the current code. TASK-69 removed TimeZoneChangeReminderTest.timeZoneBroadcastMovesDeviceZoneAlarmsAndKeepsNightfall and moved its case into VerifyTimeZoneCrossingTest.eastward_beforeMorningTime_dateCrossesForward. Its broadcast() helper waits on the receiver's goAsync PendingResult future. TimeChangeReceiver -> DeviceClockChanged.handle calls pendingResult.finish() only after NotificationAlarmRebuilder.rebuild() returns (TASK-90/86), so the test already waits for the whole rebuild. No change needed there.
- The same kind of non-deterministic wait was fixed in two sibling notification tests:
  - VerifyReschedulingEndToEndTest: setUp and the rapid-toggle 'final state' check slept 600 ms (settle()). Under load, a rebuild of an intermediate state (e.g. Omer on) could still be running when the assertion read the alarms. The test's observer lambda now records the AlarmSettings it finished rebuilding (null while running), and awaitSettled() waits until that equals the persisted settings. settle() is removed; the final assertion is unchanged (now with the message).
  - PersonalEventReminderAlarmsTest.startProcess: it waited for scheduled.size >= expected, which the second start already met, then 100 ms, then cancelled. So the 'no duplicates' check could run before (or without) the second rebuild. It now waits on a CompletableDeferred completed by the process-start rebuild.
- Other async waits checked and left as is: AlarmSettingsTest/DailyCategorySettingsTest (single-threaded runBlocking + yields, deterministic); IntegrationVerifierSettingsFlowTest (smoke start, no alarm assertions); UI-test awaitUntil helpers (wait on single view-model state values, not multi-step alarm writes; outside notifications).
- No overlap with TASK-99 lines (neither file uses the removed scheduler methods).

Verification (evidence in /Users/daniel/.paseo/evidence/task-101/):
- stress.sh / stress.log / run-N.log: 20 reruns (--rerun) of VerifyReschedulingEndToEndTest (2), PersonalEventReminderAlarmsTest (7), VerifyTimeZoneCrossingTest (9) and TimeZoneChangeReminderTest (1), with every core busy (10 'yes' loops): 20/20 passed.
- gate.log: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug --rerun-tasks under the same CPU load: BUILD SUCCESSFUL; 1168 tests, 0 failures, 0 errors, 8 skipped.
- Limitation: Gradle locks the project, so the class reruns ran under synthetic CPU load rather than alongside a concurrent full-suite run in this worktree. The full suite (which includes these classes) passed once under load.
- No device-visible change, so no android-debug run. No handover findings.

CI run 49917665415 passed on master (ad80e75f77b8eab6f4bd0b26909cc65d90d16398).
<!-- SECTION:NOTES:END -->
