---
id: DRAFT-70
title: >-
  Omer notification opens the previous count; stale Tonight notices; main switch
  on with both reminders off
status: Draft
assignee: []
created_date: '2026-12-23T12:56:05Z'
labels:
  - omer
  - notifications
  - halacha
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Origin: TASK-121 halachic review, Astra finding 9 (High) — /tmp/task-121-reviews/astra/REPORT.md, data in /tmp/task-121-reviews/astra/data/omer.txt, omer-off.txt, probe.log. Owner (2026-12-23): make it a draft.

Problems found (New York, 2026-04-15 example: day 13, sunset 19:35, day 14 from tonight, alert at 20:18):
- The Omer evening alert links to the evening's civil date (notifications/ReminderAlarmPlan.kt, NotificationAlarmReceiver.kt, NotificationPoster.kt). The day sheet for that date shows day 13 above the times and day 14 below, so the user tapping "count day 14" first sees day 13. After midnight, or reopening later, that civil date no longer qualifies for Tonight (DayDetailViewModel), so the new count can disappear.
- The new count is shown from sunset, with no "count from <nightfall>" time; counting guidance favours nightfall.
- Posted "Tonight" Omer notices have per-date tags and no timeout, so older ones can stay in the notification shade.
- The Omer main switch can stay on with both child switches (evening, morning) off (ui/settings/NotificationsSection.kt, PreferencesRepository.kt).

Proposal (from the review): link to the counted Hebrew day or focus the correct count; label daytime vs tonight and show "from <time>"; expire stale notices; make the main switch reflect at least one active child. Keep the underlying count, which is correct. Which nightfall the reminder uses is being decided in TASK-133.1 (zmanim methods).
<!-- SECTION:DESCRIPTION:END -->
