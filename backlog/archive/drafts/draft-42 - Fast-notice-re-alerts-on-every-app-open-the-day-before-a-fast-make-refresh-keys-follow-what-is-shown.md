---
id: DRAFT-42
title: >-
  Fast notice re-alerts on every app open the day before a fast; make refresh
  keys follow what is shown
status: Draft
assignee: []
created_date: '2026-12-16T13:25:57Z'
labels:
  - state-machine
  - notifications
  - bug
  - location
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: the settings-diff observers (review §3 X6, §4 M3, §5.1).

Problem (hypothesis): `DailyCategory.FASTS.settings` holds the raw `prefs.currentLocation` (`notifications/DailyNotificationRefresh.kt:28`), a full `Location` with coordinates, elevation and geocoded names. The shell takes a new fix whenever the user returns to the app at least 60 s after the last one (`ui/navigation/AppStartupEffects.kt:70-74`, `ui/navigation/ShellViewModel.kt:42-49,59`). The fixer reuses a last-known fix only while it is under 2 minutes old (`data/LocationFix.kt:48-54`), so a new fix almost always differs by jitter. Each one enqueues a Fasts refresh (`notifications/NotificationAlarmRebuilder.kt:240-254`, `DailyNotificationWorker.kt:172-186`). On the day before a fast that run posts the fast notice again (`DailyNotificationWorker.kt:90-109`). `NotificationPoster.post` does not set `setOnlyAlertOnce` (`notifications/NotificationPoster.kt:208-241`), so the notice alerts again, and comes back if it was dismissed. The same raw-fix key makes `AlarmSettings.devicePosition` (`NotificationAlarmRebuilder.kt:43,58`) reconcile every alarm on each open, and `WidgetSettings.devicePosition` (`widget/WidgetRefreshing.kt:34,46`) redraw every widget. The Calendar, Agenda and DayDetail view models reload on any preferences emission (`ui/calendar/CalendarViewModel.kt:239-245`, `ui/agenda/AgendaViewModel.kt:145`).

Proposal: a refresh key is what the consumer shows or schedules, not its raw inputs.
- Fasts: tomorrow's fasts with their start/end minute at the device position.
- Alarm rebuild: optionally, skip `scheduleAll` when the plan's `(AlarmId, trigger minute, expiry)` set is unchanged.
- Widgets: the snapshot's displayed fields.
- Posting an update to an existing daily notice uses `setOnlyAlertOnce(true)`.

The complementary fix at the source, storing a fix only after a material move, is part of the device-position draft.

Tests to add:
- in `notifications/DailyCategorySettingsTest.kt`, a jittered fix (same place ±0.0001°, different geocoded name) triggers no Fasts refresh, while a real move that changes the fast's minutes does (`:55` today pins any position change as a refresh);
- a worker test where two Fasts refreshes with the same output post once;
- `AlarmSettingsTest` / `WidgetRefreshing` equivalents for jitter.

Review: specs/reviews/2026-12-16-state-machines.md §4 M3, §5.1.
<!-- SECTION:DESCRIPTION:END -->
