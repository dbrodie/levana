---
id: DRAFT-49
title: Shushan Purim is announced as a holiday notice in the Diaspora
status: Draft
assignee: []
created_date: '2026-12-21T19:09:13Z'
labels:
  - notifications
  - holidays
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-123. `holidayReminders` (`notifications/DailyNotificationWorker.kt`) treats Shushan Purim (RABBINIC in `data/HolidayMapper.kt`) as a separate holiday everywhere. So a Diaspora user gets "Today is Purim" and "Shushan Purim begins tonight" on Purim day (before TASK-123 it was "Shushan Purim begins tomorrow" with 1+ days before). Outside Jerusalem (and walled cities) Shushan Purim isn't observed, and in Jerusalem the 14th's "Purim" notice is the one that doesn't apply.

Repro: `scripts/dayinfo 2026-03-03 --city "New York" --all-reminders --set holidayNotifyDaysBefore=0`. The test `HolidayRemindersTest.purimBeginsAtNight` records the current behaviour.

Proposal: the owner decides which Purim each place gets (Diaspora/Israel: Purim only; Jerusalem: Shushan Purim, which needs a place concept), or treat Shushan Purim as continuing Purim's occurrence, so it is never said to "begin".
<!-- SECTION:DESCRIPTION:END -->
