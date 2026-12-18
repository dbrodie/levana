---
id: TASK-111
title: '"Morning of" candle-lighting reminder fires on Shabbat or Yom Tov itself'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T19:38:53Z'
updated_date: '2026-12-18T08:13:40Z'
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

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 No candle-lighting reminder is posted on Shabbat or Yom Tov in either mode (morning-of, hours-before)
- [ ] #2 The erev reminder of a Shabbat/Yom Tov run lists each later candle lighting in the run as an extra line (e.g. 'Candle lighting Sat night 8:58 PM'), English and Hebrew
- [ ] #3 Unit tests cover the dates in the description (Shabbat→Yom Tov, two-day Yom Tov, Yom Tov→Shabbat, plain Shabbat unchanged), Israel and Diaspora, both modes
- [ ] #4 Full gate passes; verified on an emulator with a notification posted for a run's erev
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. ReminderAlarmPlan.candleLightingAlarm(): return null when the date itself is Shabbat/Yom Tov (new ZmanimRepository.isHolyDay), so no reminder is planned on a holy day in either mode, nor as dueCandleLighting/overdue/previousEvening.
2. For an erev (date not holy, next day holy), collect each later candle lighting of the run: every following evening d while d+1 is holy, with getCandleLightingInstant(d) in the device zone, and whether it waits for nightfall (repository rule: lit from an existing flame unless going into Shabbat). New ReminderAlarm.CandleLighting.laterLightings: List<LaterCandleLighting(date, time, afterNightfall)>.
3. Carry the list through the alarm Intent (NotificationAlarmScheduler extra, decoded in NotificationAlarmReceiver, old alarms without it decode to empty) and through the late-post path (DailyNotificationWorker / rebuilder -> NotificationPoster.postCandleLighting).
4. candleLightingNotificationText: one extra ' · ' part per later lighting between candle lighting and the end, e.g. 'Candle lighting Saturday night 8:58 PM' / 'Candle lighting Friday 7:01 PM' (full weekday as in the existing 'Yom Tov ends Monday ...'); Hebrew strings in values-iw. Expanded text shows one per line.
5. Tests: plan tests for Sat 2026-09-12 (RH), Sat 2029-05-19 (Shavuot), Shemini Atzeret 2026-10-02/03, Pesach 2026-04-01/02, Shavuot Fri 2026-05-22, a 3-day RH Thu/Fri->Shabbat in 2026-2030 if one exists, plain Shabbat and plain one-day Yom Tov; Israel and Diaspora; morning-of and hours-before; assert dates, triggers and later lightings. Text tests EN/HE. Rescheduling tests: Intent round trip, rebuild (boot/time-zone/settings) yields the same plan. Update existing tests that expected holy-day alarms.
6. Gate incl. verifyRoborazziDebug; emulator check for Fri 2026-09-11 (RH from Saturday night); evidence in /Users/daniel/.paseo/evidence/task-111/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision 2026-12-17: option (b) — no candle-lighting reminder on the holy day itself; the erev reminder gets an extra line for the later candle lighting (e.g. 'Candle lighting Sat night 8:58 PM'). Not started yet (owner).

Owner, 2026-12-18: start; add tests.
<!-- SECTION:NOTES:END -->
