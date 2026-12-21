## Draft: Shushan Purim is announced as a holiday notice in the Diaspora
labels: notifications, holidays

Found in TASK-123. `holidayReminders` (`notifications/DailyNotificationWorker.kt`) treats Shushan Purim (RABBINIC in `data/HolidayMapper.kt`) as a separate holiday everywhere. So a Diaspora user gets "Today is Purim" and "Shushan Purim begins tonight" on Purim day (before TASK-123 it was "Shushan Purim begins tomorrow" with 1+ days before). Outside Jerusalem (and walled cities) Shushan Purim isn't observed, and in Jerusalem the 14th's "Purim" notice is the one that doesn't apply.

Repro: `scripts/dayinfo 2026-03-03 --city "New York" --all-reminders --set holidayNotifyDaysBefore=0`. The test `HolidayRemindersTest.purimBeginsAtNight` records the current behaviour.

Proposal: the owner decides which Purim each place gets (Diaspora/Israel: Purim only; Jerusalem: Shushan Purim, which needs a place concept), or treat Shushan Purim as continuing Purim's occurrence, so it is never said to "begin".

## Draft: Yom Tov right after Shabbat begins at nightfall, not sunset
labels: notifications, holidays, halacha

Found in TASK-123. The shared start rule (`ZmanimRepository.getObservanceStart`, sunset of the previous day) is what the task asked for. But when the eve is Shabbat (Erev Pesach 2025, Shavuot or Rosh Hashanah on Sunday), Yom Tov's candles and melacha change only after Shabbat ends (tzait/havdalah time). From sunset on Shabbat the notice says "Pesach has begun", and before it "begins tonight". Both are correct about the Hebrew date. Nothing tells the user the evening starts with Shabbat's end.

Evidence: `/tmp/TASK-123/dayinfo_2025_erev_pesach_shabbat.txt`.

Proposal: a halachic reviewer decides whether the notice should add "after Shabbat" / "במוצאי שבת" when the eve is Shabbat. Also whether "has begun" should wait for nightfall there. If so, it fits next to the candle-lighting texts (DRAFT-44..46).

## Draft: Holiday notices can post after sunset because the daily run has no fixed time
labels: notifications

Found in TASK-123 (the task asked to mention it here). The worker is a 1-day `PeriodicWorkRequest` with no time of day, so on the eve the notice can come after sunset. TASK-123 makes that text correct ("Pesach has begun" / "הערב: פסח"), and the delivery log keys the eve as one step, so a later run that evening doesn't post again. But a notice whose only purpose is preparation ("begins tonight") is less useful when posted at 21:00. The "0 days before" setting means "on the eve before sunset", and the worker can't guarantee that.

Proposal: schedule the holiday notice as an alarm at a fixed morning time (like the candle-lighting morning reminder) or a few hours before sunset. Then "has begun" becomes the rare late case.
