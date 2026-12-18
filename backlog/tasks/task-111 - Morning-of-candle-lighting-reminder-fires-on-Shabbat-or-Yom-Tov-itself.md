---
id: TASK-111
title: '"Morning of" candle-lighting reminder fires on Shabbat or Yom Tov itself'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T19:38:53Z'
updated_date: '2026-12-18T09:07:06Z'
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
- [x] #1 No candle-lighting reminder is posted on Shabbat or Yom Tov in either mode (morning-of, hours-before)
- [x] #2 The erev reminder of a Shabbat/Yom Tov run lists each later candle lighting in the run as an extra line (e.g. 'Candle lighting Sat night 8:58 PM'), English and Hebrew
- [x] #3 Unit tests cover the dates in the description (Shabbat→Yom Tov, two-day Yom Tov, Yom Tov→Shabbat, plain Shabbat unchanged), Israel and Diaspora, both modes
- [x] #4 Full gate passes; verified on an emulator with a notification posted for a run's erev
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

Implemented and tested on commit 4d733bea (branch task-111-erev-reminder-lines).

Change: candleLightingAlarm() returns null for a date that is itself Shabbat/Yom Tov (new ZmanimRepository.isHolyDay), so no reminder is planned on a holy day in either mode, whether as a future alarm, overdue, the late 'due' post or the previous evening's. The erev reminder carries laterLightings (date, device-zone time, afterNightfall via ZmanimRepository.lightsAfterNightfall) through the alarm Intent (EXTRA_LATER_CANDLE_LIGHTINGS; alarms set by older versions have none and post as before) and the worker's late-post path. The text adds one ' · ' part (one line expanded) per later lighting between the erev's lighting and the end: 'Candle lighting Saturday night 7:50 PM' / 'Candle lighting Friday 7:46 PM'; Hebrew 'הדלקת נרות יום שבת בלילה בשעה …' / 'הדלקת נרות יום שישי בשעה …'. specs/PROJECT_SPEC.md Reminders line updated.

Tests: ErevCandleLightingPlanTest covers Diaspora (NY) and Israel (Jerusalem), morning-of and hours-before: RH 2026 from Shabbat (Fri 09-11), Shavuot 2029 from Shabbat (Fri 05-18), Shemini Atzeret 2026 (Fri 10-02), Pesach 2026 (Wed 04-01, three-day run in the Diaspora), 7th day of Pesach 2026 (Tue 04-07), Shavuot 2026 into Shabbat (Thu 05-21), RH 2028 Thu/Fri into Shabbat (Wed 09-20, three-day run), plain Shabbat (Fri 2026-10-23) and plain one-day Yom Tov (Yom Kippur 2026). Each asserts the planned dates, trigger instant, lighting, end, extra lines and their times, and that plans made at several times on every day of the run have nothing for or firing on a holy day. A 2026–2030 sweep checks the same for every date. ErevCandleLightingReschedulingTest goes through NotificationAlarmRebuilder (boot via the worker's late-post path, clock/zone change, settings change): the Intent extras, triggers and the posted text; nothing scheduled or posted on Sat/Sun 2026-09-12/13. NotificationTextsTest covers the EN/HE text, 12h/24h and expanded. Existing tests that expected holy-day reminders were updated (PostMidnightCandleLightingTest, ReminderAlarmPlanTest Pesach, ReminderExpiryTest post-midnight, VerifyReschedulingEndToEndTest now picks a plain Friday). Post-midnight lighting only happens at nightfall on a holy day, so it now only appears as a later line.

Gate: assembleDebug, testDebugUnitTest (1268 tests, 0 failures, 8 skipped), lintDebug (0 errors), verifyRoborazziDebug all passed (exit 0).

Emulator (one headless Levana_Agent_Template_API_36_1, stopped afterwards): clock set to Fri 2026-09-11 07:40 New York, GPS New York, Diaspora, morning-of 8:00. dumpsys alarm showed candle alarms only for 09-11 08:00 and 09-18 08:00. At 08:00 the notice posted 'Candle lighting at 6:53 PM · Candle lighting Saturday night 7:50 PM · Yom Tov ends Sunday 7:49 PM'. After setting the clock to Sat 09-12 07:59:45 the app re-planned (TimeSet). The only candle alarm left was 09-18, and nothing was posted on Saturday. Evidence: /Users/daniel/.paseo/evidence/task-111/ (README.md, screenshots, dumpsys, logcat). Limitation: on the device only the morning-of mode was checked; hours-before and Israel are covered by unit tests.

Handover: backlog/handover/TASK-111.md has one proposed draft (the wording of the new lines; owner review).

CI run 50261920165 passed on master (446f43dcd4f976166f885800f2409c3a9ab0870c).
<!-- SECTION:NOTES:END -->
