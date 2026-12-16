---
id: TASK-99
title: >-
  Remove production API that only tests call (NotificationAlarmScheduler
  single-reminder methods, ZmanimRepository.getSunsetTime)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T05:50:06Z'
updated_date: '2026-12-16T22:05:27Z'
labels:
  - chore
  - test
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-69 (test-suite review).

These have no production caller; only tests use them:
- NotificationAlarmScheduler.scheduleCandleLighting, scheduleOmerReminder, scheduleOmerMorningReminder and cancelAll(around). Production schedules through scheduleAll(plan). After TASK-69 they are still used by NotificationIdentityVerificationTest / ShiftedWindowReconciliationTest (as a stand-in for a previous version's alarms) and VerifyReschedulingEndToEndTest; check `grep -rn 'scheduleCandleLighting\|scheduleOmerReminder\|cancelAll(' app/src`.
- ZmanimRepository.getSunsetTime (ZmanimHighLatitudeTest reads it; it could read Shkia from getZmanim instead).

To do: move the tests onto scheduleAll/getZmanim (or a test fixture that writes legacy alarms), then delete the methods.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Methods with no production caller are deleted (scheduleCandleLighting, scheduleOmerReminder, scheduleOmerMorningReminder, cancelAll(around), getSunsetTime)
- [x] #2 Tests use production paths (scheduleAll / getZmanim) and check the same behaviour
- [x] #3 Gate (assemble, unit tests, lint, verifyRoborazziDebug) passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. grep confirmed (2026-12-16): no production caller for scheduleCandleLighting, scheduleOmerReminder, scheduleOmerMorningReminder, cancelAll(around) (no caller at all) or ZmanimRepository.getSunsetTime.
2. ShiftedWindowReconciliationTest: set the 'previous version' alarms with scheduleAll(plan) on a scheduler with a throwaway registry (same identities, nothing in the real registry) instead of scheduleOmerMorningReminder.
3. ReminderExpiryTest: drop 'alarms from the old scheduling helpers carry no expiry' — it tests only the deleted helper; the no-expiry legacy delivery is covered by 'an alarm set by an older version, without an expiry, still posts'.
4. ZmanimHighLatitudeTest: read Sunset from getZmanim instead of getSunsetTime.
5. Delete the methods, CANCEL_WINDOW_DAYS and now-unused imports; fix KDoc references to cancelAll.
6. Gate: AGENTS.md command + :app:verifyRoborazziDebug.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit e18e2098: `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` (per-worktree daemon) — BUILD SUCCESSFUL, exit 0. No production behaviour change (removed code had no callers).
- Grep re-check before removing: all five methods had no production caller; cancelAll(around) had no caller at all (only NotificationManager.cancelAll() matches in tests).
- NotificationAlarmScheduler: removed the three single-reminder helpers, cancelAll(around), CANCEL_WINDOW_DAYS and unused imports; scheduleAll KDoc no longer refers to cancelAll.
- ZmanimRepository.getSunsetTime removed; ZmanimHighLatitudeTest reads Sunset from getZmanim (same values: both from seaLevelSunset).
- ShiftedWindowReconciliationTest: 'previous version' alarms are set by scheduleAll(plan) through a throwaway registry (same identities, unknown to the app's registry); assertions unchanged (30 May still pending proves they were set).
- ReminderExpiryTest: dropped 'alarms from the old scheduling helpers carry no expiry' — it tested only the deleted helper; delivery of a no-expiry legacy alarm stays covered by 'an alarm set by an older version, without an expiry, still posts'.
- Net lines in app/: +11 / −99 (88 removed). TimeZoneChangeReminderTest not touched. No handover findings.

CI run 49915397572 passed on master (c59aa653e75e29382b0f379e84bbd595b2ebb0bd).
<!-- SECTION:NOTES:END -->
