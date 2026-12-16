---
id: DRAFT-11
title: >-
  Notification coverage gaps: boot rebuild, DST fall-back morning,
  Israel/Diaspora switch with a pending second-day alarm, contact birthday
  update values
status: Draft
assignee: []
created_date: '2026-12-16T05:50:07Z'
updated_date: '2026-12-16T05:50:14Z'
labels:
  - test
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-69 (test-suite review); no bug is known, these paths have no test:
- BootReceiver: nothing checks the BOOT_COMPLETED registration, the enqueueImmediate call, or that a rebuild after reboot (alarms cleared, registry still listing them) sets them again.
- DST fall-back: no test for a morning reminder time in the repeated hour on the fall-back day (only the spring-forward gap: ReminderAlarmPlanTest 'a morning time inside the DST gap moves forward').
- Switching Israel/Diaspora while a second-day Yom Tov candle alarm is pending: only plan-level coverage (PostMidnightCandleLightingTest 2036, ReminderAlarmPlanTest Pesach window), no reconcile test that the alarm is cancelled.
- Full daily-worker run that posts a due candle notice (requested == null path) is only covered at rebuilder level (SettingsRebuildOverdueCandleTest).
- Contact birthday update: data/FakeContactsProvider.update ignores the ContentValues, so repository tests would pass if setBirthday wrote the wrong date to an existing row; only verifyio/VerifyProviderMainThreadTest's ContactsWorld checks it. Make the fake store updates and assert the written date in ContactBirthdayRepositoryIoTest.
Related open tasks: TASK-33 (late delivery after a forward clock jump), TASK-34 (late-firing morning alarm).
<!-- SECTION:DESCRIPTION:END -->
