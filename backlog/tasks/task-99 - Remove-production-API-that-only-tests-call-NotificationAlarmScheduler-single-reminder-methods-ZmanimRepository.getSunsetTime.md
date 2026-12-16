---
id: TASK-99
title: >-
  Remove production API that only tests call (NotificationAlarmScheduler
  single-reminder methods, ZmanimRepository.getSunsetTime)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T05:50:06Z'
updated_date: '2026-12-16T21:51:00Z'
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
