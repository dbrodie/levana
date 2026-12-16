---
id: DRAFT-13
title: >-
  Reminder alarms can post up to about an hour late (inexact
  setAndAllowWhileIdle)
status: Draft
assignee: []
created_date: '2026-12-16T06:05:46Z'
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
