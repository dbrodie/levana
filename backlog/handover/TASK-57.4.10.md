# TASK-57.4.10 handover

## Coordinator note: icon clash with TASK-57.12 (not a draft)

Owner decision 2026-12-17 (TASK-57.4.10 glyph option C): month-grid Havdalah chips use `Icons.Outlined.LocalFireDepartment`, and candle-lighting chips use the Material Symbols "candle" glyph (`res/drawable/ic_candle.xml`). TASK-57.12's icon map gives LocalFireDepartment to yahrzeit everywhere and Bedtime to Havdalah, and plans WbTwilight for candle lighting. TASK-57.4.10 doesn't change any yahrzeit icon. Please update TASK-57.12 so its map matches: Havdalah = LocalFireDepartment, candle lighting = candle, and a different yahrzeit icon (or the owner accepts the shared flame).

## Draft: Today widget omits that evening's candle lighting in the middle of a Shabbat / Yom Tov run
labels: bug, widget

Found during TASK-57.4.10 (owner's edge-case check, AC #6). Code reading only; not reproduced on a device.

`TodayWidgetSnapshots.shabbatTimes()` (`widget/TodayWidgetSnapshot.kt:79-108`) picks the run of consecutive holy days whose havdalah is today or later, and shows the run's **first** candle lighting (the first evening with candles that isn't preceded by one) with the run's final havdalah. In the middle of a run, the candles lit that evening from an existing flame are never shown:

- Saturday before Yom Tov, e.g. New York Sat 2029-05-19 (Shavuot from Saturday night): the widget shows "Candle lighting Fri 7:5x · Havdalah Mon 9:00 PM"; the Yom Tov candle lighting that night (8:58 PM, tzeit) is missing, and the candle lighting shown is already past. Same for Rosh Hashanah on Sunday (Sat 2026-09-12), Sukkot / Shemini Atzeret starting Saturday night (2026-10-03, 2027-10-16, 2030-10-12), Pesach 2029-03-31.
- First day of a two-day Yom Tov, e.g. New York Tue 2028-04-11 (Pesach day 1): shows Monday's lighting, not that night's lighting at tzeit (8:13 PM).

The data layer has the right value: `ZmanimRepository.getShabbatInfo(date)` / `getCandleLightingInstant(date)` give that evening's lighting (nightfall) and no havdalah (verified for 2026–2030 in TASK-57.4.10's notes). The day sheet, Agenda and reminders already show it.

Proposal: when today is itself a holy day and candles are lit again tonight, show tonight's candle lighting (dated today) instead of the run's first one; keep the final havdalah. Add unit tests for the dates above in Diaspora and Israel modes.

## Draft: "Morning of" candle-lighting reminder fires on Shabbat or Yom Tov itself
labels: notifications

Found during TASK-57.4.10 (AC #6). Code reading only; not reproduced on a device. **Owner decision (2026-12-17): option (b).** No reminder on the holy day itself; the erev reminder (the run's first evening) gets an extra line for the later candle lighting, e.g. "Candle lighting Sat night 8:58 PM". To be opened as a task, not started.

`candleLightingAlarm()` (`notifications/ReminderAlarmPlan.kt:206-240`) schedules a reminder for every date whose evening has candles. In "Morning of" mode the trigger is that date at the chosen time (default 8:00). When that date is itself Shabbat or Yom Tov (candles lit that night from an existing flame), the notification is posted on the holy day morning:

- Sat 2029-05-19 (before Shavuot), Sat 2026-09-12 (Rosh Hashanah from Saturday night), Sat 2026-10-03 (Shemini Atzeret → Simchat Torah, Diaspora);
- first day of a two-day Yom Tov, e.g. Thu 2026-04-02 (Pesach, Diaspora);
- Yom Tov on Friday going into Shabbat, e.g. Fri 2026-05-22 (Shavuot, going into Shabbat).

The time and body are correct ("Candle lighting at 8:58 PM · Yom Tov ends Mon …"). Options considered: (a) keep as is; (b) chosen: drop the holy-day reminder and add its candle lighting as an extra line to the erev reminder; (c) skip it on holy days. "Hours before" mode is affected the same way (its trigger, e.g. two hours before nightfall, also falls on the holy day), so (b) applies to both modes.

## Draft: Walkthrough mini-month still shows the old "Candles" and "Yahrzeit" chips
labels: walkthrough, design-review, store-listing

Found during TASK-57.4.10 (emulator check, evidence `/Users/daniel/.paseo/evidence/task-57.4.10/emulator/01_launch.png`). The first walkthrough page draws its own mini month (`ui/walkthrough/WalkthroughIllustrations.kt`, not the real `DayCell`). It still shows a "Candles" chip on Friday and a generic "Yahrzeit" chip. Since TASK-57.4.10 the month grid shows the candle glyph with the candle-lighting time, the havdalah flame with its time on Shabbat, and event names. Proposal: make the illustration's chips follow the grid (reuse `DayChipView`, or draw the same glyph + time and an event name), so the walkthrough stays a faithful picture. Re-record the walkthrough baselines. The walkthrough is part of the store listing.
