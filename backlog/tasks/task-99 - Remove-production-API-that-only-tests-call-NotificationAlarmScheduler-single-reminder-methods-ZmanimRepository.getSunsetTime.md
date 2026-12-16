---
id: TASK-99
title: >-
  Remove production API that only tests call (NotificationAlarmScheduler
  single-reminder methods, ZmanimRepository.getSunsetTime)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T05:50:06Z'
updated_date: '2026-12-16T21:52:18Z'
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

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. grep confirmed (2026-12-16): no production caller for scheduleCandleLighting, scheduleOmerReminder, scheduleOmerMorningReminder, cancelAll(around) (no caller at all) or ZmanimRepository.getSunsetTime.
2. ShiftedWindowReconciliationTest: set the 'previous version' alarms with scheduleAll(plan) on a scheduler with a throwaway registry (same identities, nothing in the real registry) instead of scheduleOmerMorningReminder.
3. ReminderExpiryTest: drop 'alarms from the old scheduling helpers carry no expiry' — it tests only the deleted helper; the no-expiry legacy delivery is covered by 'an alarm set by an older version, without an expiry, still posts'.
4. ZmanimHighLatitudeTest: read Sunset from getZmanim instead of getSunsetTime.
5. Delete the methods, CANCEL_WINDOW_DAYS and now-unused imports; fix KDoc references to cancelAll.
6. Gate: AGENTS.md command + :app:verifyRoborazziDebug.
<!-- SECTION:PLAN:END -->
