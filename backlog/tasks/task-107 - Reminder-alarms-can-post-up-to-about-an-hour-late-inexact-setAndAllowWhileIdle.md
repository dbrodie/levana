---
id: TASK-107
title: >-
  Reminder alarms can post up to about an hour late (inexact
  setAndAllowWhileIdle)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T06:05:46Z'
updated_date: '2026-12-17T12:09:52Z'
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision 2026-12-17: do what Fossify Calendar does — declare USE_EXACT_ALARM (auto-granted, no user prompt; Play allows it for calendar apps that notify about upcoming events) and schedule reminders with setExactAndAllowWhileIdle. minSdk is 34, so no SCHEDULE_EXACT_ALARM fallback for old versions. Play Console needs the exact-alarm declaration at the next release (coordinator/owner).
<!-- SECTION:NOTES:END -->
