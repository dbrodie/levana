---
id: TASK-107
title: >-
  Reminder alarms can post up to about an hour late (inexact
  setAndAllowWhileIdle)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T06:05:46Z'
updated_date: '2026-12-17T12:10:40Z'
labels:
  - notifications
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-10 (per-event reminders); applies to all reminder alarms, not only events.

NotificationAlarmScheduler schedules every reminder (candle lighting, Omer, holiday/fast reminders and, since TASK-10, per-event reminders) with AlarmManager.setAndAllowWhileIdle, which is inexact. On the API 36 emulator 'dumpsys alarm' shows windows such as 'origWhen=2026-12-17 09:00:00.000 window=+45m22s' and '+1h0m0s' for Levana's alarms (evidence: /Users/daniel/.paseo/evidence/task-10/12-dumpsys-after-rivka-edit.txt). In the emulator run they fired within seconds, but on a real idle device the system may batch them anywhere in that window.

A user who picks 'Reminder time 9:00' for a yahrzeit, or relies on the candle-lighting reminder, may get it well after the chosen time.

Options to evaluate: setWindow with a short window (e.g. 5–10 min); setExactAndAllowWhileIdle behind SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM (Play policy limits USE_EXACT_ALARM to alarm/calendar apps — a calendar app may qualify) with a fallback when canScheduleExactAlarms() is false. Needs an owner decision on the permission.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Manifest declares android.permission.USE_EXACT_ALARM
- [ ] #2 NotificationAlarmScheduler schedules every reminder alarm (candle lighting, Omer evening/morning, personal events) with setExactAndAllowWhileIdle when canScheduleExactAlarms() is true
- [ ] #3 When canScheduleExactAlarms() is false the scheduler falls back to setAndAllowWhileIdle instead of throwing SecurityException
- [ ] #4 Non-reminder AlarmManager uses (widget refresh, launcher-icon date roll-over) are reviewed and the decision recorded
- [ ] #5 Robolectric tests assert reminder alarms are exact; one test covers the fallback
- [ ] #6 ARCHITECTURE_SPEC records the exact-alarm policy
- [ ] #7 On an emulator, dumpsys alarm shows Levana reminder alarms as exact (no window), a reminder fires on time, and USE_EXACT_ALARM is granted
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Add USE_EXACT_ALARM to AndroidManifest.
2. In NotificationAlarmScheduler.schedule(id, ...) replace setAndAllowWhileIdle with setExactAndAllowWhileIdle guarded by canScheduleExactAlarms(); else the existing inexact call. Single place.
3. Leave WidgetUpdater and DateRollover setWindow(RTC) alarms as they are: non-wakeup maintenance refreshes with deliberate windows, not user-facing reminders.
4. Tests: enable ShadowAlarmManager.setCanScheduleExactAlarms(true) in ReminderAlarmSchedulingTest and PersonalEventReminderAlarmsTest, assert windowLengthMs == 0 (WINDOW_EXACT); add fallback test with exact alarms disallowed (window heuristic, no throw).
5. ARCHITECTURE_SPEC: one-line policy under notifications.
6. Gate + verifyRoborazziDebug; emulator check via dumpsys alarm/package/appops and a near-term reminder.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision 2026-12-17: do what Fossify Calendar does — declare USE_EXACT_ALARM (auto-granted, no user prompt; Play allows it for calendar apps that notify about upcoming events) and schedule reminders with setExactAndAllowWhileIdle. minSdk is 34, so no SCHEDULE_EXACT_ALARM fallback for old versions. Play Console needs the exact-alarm declaration at the next release (coordinator/owner).
<!-- SECTION:NOTES:END -->
