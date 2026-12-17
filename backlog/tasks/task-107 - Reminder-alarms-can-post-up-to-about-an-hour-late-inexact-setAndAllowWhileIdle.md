---
id: TASK-107
title: >-
  Reminder alarms can post up to about an hour late (inexact
  setAndAllowWhileIdle)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T06:05:46Z'
updated_date: '2026-12-17T14:55:47Z'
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
- [x] #1 Manifest declares android.permission.USE_EXACT_ALARM
- [x] #2 NotificationAlarmScheduler schedules every reminder alarm (candle lighting, Omer evening/morning, personal events) with setExactAndAllowWhileIdle when canScheduleExactAlarms() is true
- [x] #3 When canScheduleExactAlarms() is false the scheduler falls back to setAndAllowWhileIdle instead of throwing SecurityException
- [x] #4 Non-reminder AlarmManager uses (widget refresh, launcher-icon date roll-over) are reviewed and the decision recorded
- [x] #5 Robolectric tests assert reminder alarms are exact; one test covers the fallback
- [x] #6 ARCHITECTURE_SPEC records the exact-alarm policy
- [x] #7 On an emulator, dumpsys alarm shows Levana reminder alarms as exact (no window), a reminder fires on time, and USE_EXACT_ALARM is granted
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

Implementation (commit 73e784cf): USE_EXACT_ALARM in the manifest; NotificationAlarmScheduler.schedule() calls setExactAndAllowWhileIdle(RTC_WAKEUP) when canScheduleExactAlarms(), else the previous setAndAllowWhileIdle (no SecurityException). Only scheduler change; holiday/fast notices are posted by the daily worker, not alarms, so the exact alarms are candle lighting, Omer evening/morning and personal events.

AlarmManager call-site review: WidgetUpdater (widget refresh) and icon/DateRollover (midnight roll-over, launcher icon, dev-override re-plan) use non-wakeup setWindow(RTC, 10 min window). Left as is: maintenance work, not user-facing reminders; a few minutes' slack is intended and avoids waking the device. NotificationIdentityVerificationTest's setAndAllowWhileIdle simulates a legacy alarm and stays.

Tests: ReminderAlarmSchedulingTest and PersonalEventReminderAlarmsTest enable ShadowAlarmManager.setCanScheduleExactAlarms(true) (Robolectric defaults to false) and assert WINDOW_EXACT + allowWhileIdle (+ RTC_WAKEUP); new test 'without exact-alarm access reminders fall back to inexact alarms instead of failing' asserts WINDOW_HEURISTIC with the same triggers. Other Robolectric tests run the fallback path (default false) and are unchanged. ARCHITECTURE_SPEC notification policy line updated.

Verification, tested commit 73e784cf:
- Gate: assembleDebug, testDebugUnitTest (189 classes, 0 failures), lintDebug, verifyRoborazziDebug — BUILD SUCCESSFUL (evidence gate.log).
- Emulator Levana_Agent_Template_API_36_1 (API 36.1, Jerusalem): dumpsys package shows android.permission.USE_EXACT_ALARM: granted=true (no prompt); appops SCHEDULE_EXACT_ALARM default/no ops.
- Created personal event 'Exact test' today with reminder 15:05, enabled Personal events + Candle lighting: dumpsys alarm shows RTC_WAKEUP origWhen=2026-12-17 15:05:00.000 window=0 exactAllowReason=policy_permission (event) and RTC_WAKEUP origWhen=2026-12-18 08:00:00.000 window=0 exactAllowReason=policy_permission (candle lighting). Before (TASK-10 evidence) these had window=+45m/+1h. DateRollover alarm stays RTC window=+10m.
- With Levana in the background (process frozen, home screen), the reminder posted at when=1797512700147, 147 ms after the 15:05:00.000 trigger (notification tag personal_event/2026-12-17/1, channel personal_events).
- Limitation: the emulator was not forced into Doze (dumpsys deviceidle force-idle not run); exact+allowWhileIdle is the API's Doze-exempt path.
Evidence: /Users/daniel/.paseo/evidence/task-107/ (gate.log, permission-dumpsys-package.txt, appops.txt, dumpsys-alarm-after-enable.txt, dumpsys-alarm-after-1505.txt, dumpsys-notification-after-1505.txt, logcat-around-1505.txt, settings-notifications.png, event-reminder-3-05pm.png).
Handover: backlog/handover/TASK-107.md (Play Console USE_EXACT_ALARM declaration at next release).

CI run 50080464541 passed on master (7a9e1f7ffcc488b4a345fae9ea4e9e2a7857f107).
<!-- SECTION:NOTES:END -->
