---
id: TASK-86
title: Re-plan reminder alarms when the app process starts
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T19:42:56Z'
labels:
  - state-machine
  - notifications
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: who re-plans the alarms and when (review §4 M4, M1).

Problem: all three observers in `NotificationRescheduling` skip the value present at start: `drop(1)` in `notifications/NotificationAlarmRebuilder.kt:74,106` and the null-previous check at `:127`. Unconditional rebuilds happen only in the daily worker (`DailyNotificationWorker.kt:51-57`, also on boot) and `TimeChangeReceiver`. Android clears all of a package's alarms on force-stop, and some OEM battery managers do the same. After that, opening the app re-sets the midnight roll-over and the icon (`ui/navigation/AppStartupEffects.kt:85-93`) but not candle-lighting, Omer or event alarms. They return only at the next periodic worker run, which may be most of a day later; how WorkManager reschedules periodic work after a force-stop should be checked on a device.

Proposal: rebuild once when the process starts, in `NotificationRescheduling.start()`. Either call `alarmRebuilder.rebuild()` and `reconcileEvents()` once, or let the first `AlarmSettings` value through. It is idempotent (registry + `FLAG_UPDATE_CURRENT`), serialised by the mutex, and never posts. Document the trigger table from review §4 M4 in `specs/ARCHITECTURE_SPEC.md`.

Tests to add: process start with an empty AlarmManager (shadow) and a registry listing alarms → the planned alarms are set again; process start with alarms present → no duplicates, nothing posted. This overlaps draft-11's "boot rebuild" gap; a shared fixture can cover both.

Review: specs/reviews/2026-12-16-state-machines.md §4 M1, M4, §5.5.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 When the process starts, reminder alarms are re-planned once (idempotent, nothing posted); a test with an empty AlarmManager and a registry listing alarms shows them set again, and a second start adds no duplicates
- [x] #2 Gate passes; device check after a force-stop: opening the app restores the alarms (adb shell dumpsys alarm)
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. NotificationAlarmRebuilder.kt: drop the drop(1) in rebuildOnAlarmSettingsChange so the value present when NotificationRescheduling.start() runs triggers one rebuild(). In production the rebuilder has personalEvents, so rebuild() uses AlarmScope.All and also re-sets event alarms; no separate reconcileEvents() call is needed. The other two observers keep skipping their first value (the start rebuild covers them).
2. Tests: AlarmSettingsTest expects 1 rebuild for the starting value; new Robolectric test in PersonalEventReminderAlarmsTest: alarms planned, AlarmManager emptied with the registry still listing them (force-stop), observer started → same alarms set again; a second start → no duplicates, nothing posted.
3. Gate + device check (force-stop → dumpsys alarm empty → open app → alarms back).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope: one unconditional rebuild + reconcileEvents at NotificationRescheduling.start() (or let the first value through instead of drop(1)). Nothing else.

Task agent, 2026-12-16. Tested commit 82d4db18.

Change: rebuildOnAlarmSettingsChange no longer drops the first AlarmSettings value, so NotificationRescheduling.start() does one rebuild() per process. Production's rebuilder has personalEvents, so rebuild() uses AlarmScope.All and re-sets event alarms too; no separate reconcileEvents() call was needed. The other two observers are unchanged. Idempotent through the registry + FLAG_UPDATE_CURRENT; rebuild() without a delivery log never posts.

Bug reproduced: new test PersonalEventReminderAlarmsTest 'process start re-sets the alarms a force-stop cleared, without duplicates or posts' (event + candle alarms planned, AlarmManager emptied with the registry still listing them, observer started; then a second start). It fails with drop(1) restored and passes with the fix. AlarmSettingsTest now expects one rebuild for the starting value.

Gate (assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug, --no-daemon): BUILD SUCCESSFUL; 1131 tests, 0 failures, 8 skipped. Log: /Users/daniel/.paseo/evidence/task-86/gate.log

Device (own emulator Levana_Agent_Template_API_36_1, API 36.1, fresh data): enabled Settings > Notifications > Candle lighting (morning of erev). dumpsys alarm: 2 levana alarms (midnight roll-over 2026-12-17 00:00 RTC, candle lighting 2026-12-18 08:00 RTC_WAKEUP). After am force-stop: 0 (still 0 with the process not running). After opening the app: both back, same trigger times. No AndroidRuntime/NotificationRescheduling errors in logcat. Evidence: /Users/daniel/.paseo/evidence/task-86/dumpsys-alarm-{1-enabled,2-after-force-stop,3-still-stopped,4-after-reopen}.txt, screen-after-reopen.png, logcat-errors.txt.

Limitations: the old build was not run on the device for comparison (the unit test reproduces the gap); Omer and event alarms were not exercised on the device (covered by the unit test); how WorkManager reschedules the periodic worker after force-stop was not checked. The trigger table from review §4 M4 was not added to ARCHITECTURE_SPEC.md (outside the owner's scope note). No handover findings.

CI run 49886392884 passed on master.
<!-- SECTION:NOTES:END -->
