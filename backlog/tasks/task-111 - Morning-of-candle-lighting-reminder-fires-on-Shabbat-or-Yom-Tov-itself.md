---
id: TASK-111
title: '"Morning of" candle-lighting reminder fires on Shabbat or Yom Tov itself'
status: To Do
assignee: []
created_date: '2026-12-17T19:38:53Z'
updated_date: '2026-12-17T19:47:34Z'
labels:
  - notifications
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.4.10 (AC #6). Code reading only; not reproduced on a device. **Owner decision (2026-12-17): option (b).** No reminder on the holy day itself; the erev reminder (the run's first evening) gets an extra line for the later candle lighting, e.g. "Candle lighting Sat night 8:58 PM". To be opened as a task, not started.

`candleLightingAlarm()` (`notifications/ReminderAlarmPlan.kt:206-240`) schedules a reminder for every date whose evening has candles. In "Morning of" mode the trigger is that date at the chosen time (default 8:00). When that date is itself Shabbat or Yom Tov (candles lit that night from an existing flame), the notification is posted on the holy day morning:

- Sat 2029-05-19 (before Shavuot), Sat 2026-09-12 (Rosh Hashanah from Saturday night), Sat 2026-10-03 (Shemini Atzeret → Simchat Torah, Diaspora);
- first day of a two-day Yom Tov, e.g. Thu 2026-04-02 (Pesach, Diaspora);
- Yom Tov on Friday going into Shabbat, e.g. Fri 2026-05-22 (Shavuot, going into Shabbat).

The time and body are correct ("Candle lighting at 8:58 PM · Yom Tov ends Mon …"). Options considered: (a) keep as is; (b) chosen: drop the holy-day reminder and add its candle lighting as an extra line to the erev reminder; (c) skip it on holy days. "Hours before" mode is affected the same way (its trigger, e.g. two hours before nightfall, also falls on the holy day), so (b) applies to both modes.
<!-- SECTION:DESCRIPTION:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision 2026-12-17: option (b) — no candle-lighting reminder on the holy day itself; the erev reminder gets an extra line for the later candle lighting (e.g. 'Candle lighting Sat night 8:58 PM'). Not started yet (owner).
<!-- SECTION:NOTES:END -->
