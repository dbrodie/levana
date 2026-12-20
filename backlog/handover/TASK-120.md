## Draft: Tisha B'Av nidcheh: fast notice posted on Shabbat, and Shabbat shows a plain Havdalah
labels: notifications, halacha, needs-owner

Found with scripts/dayinfo during TASK-120 (evidence: /Users/daniel/.paseo/evidence/task-120/tisha-bav-2029-jerusalem.txt).

When Tisha B'Av is nidcheh (9 Av on Shabbat, fast on Sunday; e.g. 2029-07-21/22, Jerusalem):
- The daily run posts the fast notice "the day before", so on Shabbat 9 Av ("Tisha B'Av · Begins 19:42 · Ends 20:22"). TASK-111 stopped candle-lighting notices on Shabbat and Yom Tov. The owner may want the fast notice on Friday instead, or on both days.
- The Saturday day card shows "Havdalah 20:23" as on any Shabbat. The fast begins at Shabbat's sunset (19:42), before that havdalah. On motzaei Shabbat Tisha B'Av havdalah over wine is put off to Sunday night, and only the blessing over fire is said on Saturday night. The owner should decide whether the card should say so, and whether Sunday night should show a havdalah.

The same "notice on Shabbat/Yom Tov" question applies to holiday notices, e.g. "Rosh Hashanah begins tomorrow" on a Friday is fine, but holiday notices are posted on Shabbat and Yom Tov days too (e.g. "Today is Rosh Hashanah" on Sat 2026-09-12).

## Draft: dayinfo: contact birthdays and device-calendar events are not covered
labels: tooling

scripts/dayinfo (TASK-120) reads personal events from the app's JSON export file. It has no input for contact birthdays (Contacts provider) or device-calendar events, so their day-sheet rows and the birthday notices are not shown. If they are needed, an optional file of contact birthdays (name, Hebrew day, month, year) could feed ContactBirthdayRepository's occurrence logic. Low priority.
