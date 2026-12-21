---
id: TASK-123
title: >-
  Holiday notices: say tonight / tomorrow evening from when the holiday actually
  begins (sunset)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T13:32:44Z'
updated_date: '2026-12-21T19:19:25Z'
labels:
  - notifications
  - holidays
  - wording
dependencies: []
priority: medium
ordinal: 136000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-121 halachic review (both reviewers; owner asked to define it). The holiday notice says "Pesach begins tomorrow" on Erev Pesach, when Pesach begins that evening. Yom Kippur and Purim get the same.

## Why it happens
- `holidayReminders` (`notifications/DailyNotificationWorker.kt:259-285`) counts civil days from today to the holiday's **civil date**. A Hebrew day begins at the previous sunset, so a holiday whose date is tomorrow begins **tonight**.
- `holidayNotificationText` (`notifications/NotificationTexts.kt:105-117`) maps 0, 1 and n to "Today is", "begins tomorrow" and "begins in n days". Hebrew "מחר: …" is ambiguous in the same way.
- The worker is a 1-day `PeriodicWorkRequest` with no fixed time (`DailyNotificationWorker.kt:134`). So the same notice can be posted at 09:00 or at 21:00 on the eve, after the holiday has begun.
- On Erev Pesach the user also gets "Today is Erev Pesach" next to "Pesach begins tomorrow", because erevs are mapped as TORAH holidays (`data/HolidayMapper.kt:24-53`).

## KosherJava
There is no setting for this. `JewishDate` and `JewishCalendar` (2.5.0) are date-only: the Hebrew date does not advance at sunset, and nothing says when an observance begins. It only provides the pieces: `isErevYomTov()`, `isTomorrowShabbosOrYomTov()` and `hasCandleLighting()`, and from `ComplexZmanimCalendar` the sunset and `getTzais()`. The app must decide the boundary itself. It already does so for the Tonight card ("nextDay begins at today's sunset", `ui/daydetail/DayCards.kt`), so the same rule should be used here.

## Design
1. **One rule for when an observance begins** (shared with the Tonight card, not a second copy). An observance whose civil date is D begins at **sunset on D−1** for the place the notice is computed for. Use the sea-level sunset shown as Shkia. Erevs (Erev Pesach, Erev Yom Kippur, …) are **daytime** days: they are named as days ("Today is Erev Pesach"), never said to "begin".
2. **Wording is decided from the moment of posting**, compared with that start instant, not from a civil-day count:

| Situation at posting time | English | Hebrew (to review) |
|---|---|---|
| Start is later today | "Pesach begins tonight" | "פסח מתחיל הערב" |
| Start has passed and the first day is not over | "Pesach has begun" / "Tonight: Pesach" | "הערב: פסח" |
| Start is tomorrow evening | "Pesach begins tomorrow evening" | "פסח מתחיל מחר בערב" |
| Start is n ≥ 2 evenings away | "Pesach begins in n days (Wednesday evening)" | "פסח מתחיל בעוד n ימים (ביום רביעי בערב)" |
| A daytime erev, today or tomorrow | "Today is Erev Pesach" / "Tomorrow is Erev Pesach" | "היום ערב פסח" / "מחר ערב פסח" |

   Name the weekday where it helps. Strings should handle gender agreement in Hebrew: חג/חנוכה/פורים, "מתחיל" or "מתחילה". Use one neutral form if that's simpler, e.g. "הערב: פסח" and "מחר בערב: פסח".
3. **No duplicate or contradictory notices on the same day.** On Erev Pesach post one notice, e.g. "Erev Pesach today · Pesach begins tonight". Don't post the erev and the countdown separately. "Today is Pesach" the next morning is still fine.
4. The "days before" setting (0–14) counts **evenings until the start**. With 0 days the notice is posted on the eve, before sunset, not on the civil day after the first night. If the daily run has already passed by then, posting late should still produce correct text (case "has begun").
5. Place: use the same location rules as the other reminders (today the device position; when "My location" lands, that). Don't add a location concept here.

## Out of scope
- The Tonight card's content: Purim missing, and the Friday-of-Chanukah timing (separate review points).
- Candle-lighting and fast notification texts: there are separate drafts and tasks (DRAFT-44, DRAFT-45, DRAFT-46, TASK-122).
- Changing the worker to a fixed posting time. Mention it in the handover if the design shows it is needed.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 A single function gives an observance's start instant (sunset of the previous civil day for the notice's place); the Tonight card and holiday notices both use it
- [x] #2 Notice text is chosen from the posting moment vs the start: begins tonight / has begun / begins tomorrow evening / begins in n days (with weekday), in English and Hebrew
- [x] #3 Erev days are worded as daytime days (Today/Tomorrow is Erev X) and are combined with the holiday's countdown into one notice on the same day
- [x] #4 The days-before setting counts evenings until the start; 0 posts on the eve before sunset
- [x] #5 Unit tests cover posting in the morning and after sunset on the eve, the day before the eve, n days ahead, Erev Pesach on Shabbat (2025), and Chanukah/Purim (which begin at night)
- [x] #6 Verified with scripts/dayinfo --all-reminders on 2026-04-01 (Erev Pesach) and 2026-09-20 (Erev Yom Kippur) New York; evidence in task notes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. ZmanimRepository.getObservanceStart(date, location): Instant? = sea-level sunset (Shkia) of date-1. DayDetailViewModel's Tonight rule (evening = now >= sunset) uses it via getObservanceStart(nextDate); buildTonight KDoc points to it. No other DayCards change.
2. holidayReminders(now: DeviceNow-like inputs: today, instant, daysBefore, holidaysOn, startOf) returns HolidayReminder(date, holiday, timing, erev?). Timing: Today (civil day is today), HasBegun (eve after start), Tonight (eve before start), Evenings(n, weekday) n>=1 = evenings until the start. Included when the start evening is 0..daysBefore days away, or the civil day is today (unchanged 'Today is X', still only the occurrence's days rule).
3. Erev days (name 'Erev ...') are never their own notice; they ride on the next holiday's notice as 'Today is Erev X' (eve, before sunset) or 'Tomorrow is Erev X' (n = 1).
4. holidayNotificationText(context, reminder) builds the text from the timing; new en/iw strings, Hebrew neutral forms ('הערב: X', 'מחר בערב: X', 'בעוד n ימים: X (ביום רביעי בערב)', Saturday evening = 'במוצאי שבת'). Combined notice uses ' · ' and line-per-part expanded text.
5. Worker passes device instant/position and zmanimRepository; postHoliday dedup key uses the timing key so a re-run in the same phase is not reposted.
6. scripts/dayinfo reminders use the same function (posting moment configurable with --time).
7. Tests: HolidayRemindersTest (morning/after sunset on the eve, day before the eve, n days, Erev Pesach on Shabbat 2025, Chanukah, Purim, daysBefore 0), NotificationTextsTest en/iw, identity test updated.
8. Evidence: dayinfo --all-reminders 2026-04-01 and 2026-09-20 New York, morning and after sunset, under /tmp/TASK-123/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Implementation (task branch task-123-tonight-wording)
- Start rule: `ZmanimRepository.getObservanceStart(date, location)` = sea-level sunset (Shkia) of date−1. The Tonight card (DayDetailViewModel's `evening`) and the holiday notices both use it. DayCards.kt only gets a KDoc pointer.
- `holidayReminders(now, today, daysBefore, holidaysOn, startOf)` returns `HolidayReminder(date, holiday, timing, erev)`. The timing is Today / Tonight / HasBegun / Ahead(evenings, weekday). Days-before counts evenings until the start, so 0 = the eve. Erev days are never a notice of their own: the holiday's notice names them ("Today is …" on the eve before sunset, "Tomorrow is …" one evening ahead). The place is the device position, like the fast notices.
- Delivery-log key per step (`today`, `eve`, `eN`). Tonight and HasBegun share `eve`, so a second run after sunset doesn't post again.
- `scripts/dayinfo` lists the eve's notice before and from sunset when the two texts differ (README updated).

## Final strings (for owner review)
| Case | English | Hebrew |
|---|---|---|
| Civil day is today | Today is Pesach | היום פסח |
| Eve, before sunset | Pesach begins tonight | הערב: פסח |
| Eve, after sunset | Pesach has begun | הערב: פסח |
| 1 evening ahead | Pesach begins tomorrow evening | מחר בערב: פסח |
| n ≥ 2 evenings | Pesach begins in 3 days (Wednesday evening) | בעוד 3 ימים: פסח (ביום רביעי בערב); 2 → בעוד יומיים: …; Saturday → (במוצאי שבת) |
| Erev today / tomorrow (combined) | Today is Erev Pesach · Pesach begins tonight / Tomorrow is Erev Pesach · Pesach begins tomorrow evening | היום ערב פסח · הערב: פסח / מחר ערב פסח · מחר בערב: פסח |
The Hebrew avoids a verb (no מתחיל/מתחילה agreement), so the two eve cases read the same. English "Saturday evening" is plain; Hebrew uses "במוצאי שבת".

## Verification (code as committed on the task branch)
- Unit tests: HolidayRemindersTest covers the eve morning/19:00/after sunset, the day before the eve, 3 evenings ahead, days-before 0, Erev Pesach on Shabbat 2025, Erev Yom Kippur 2026, Chanukah and Purim (both begin at night), Sukkot's distinct days, Chol HaMoed, and erevs never posted alone. Also NotificationTextsTest (en/he, combined erev, expanded lines), NotificationDeliveryLogTest (one post per step) and the identity test.
- dayinfo --all-reminders, New York: /tmp/TASK-123/dayinfo_2026-04-01_{en,he}.txt and dayinfo_2026-09-20_{en,he}.txt. Erev Pesach: "Today is Erev Pesach · Pesach begins tonight", from sunset 19:20 "Pesach has begun". Erev YK: the same with sunset 18:56. Plus dayinfo_pesach_countdown_3days.txt, dayinfo_2025_erev_pesach_shabbat.txt and dayinfo_chanukah_he_0days.txt.
- Tonight card renders at 19:19 and 19:21 on 2026-04-01 NY: /tmp/TASK-123/render_1919/, render_1921/. The card appears from Shkia 19:20, unchanged.
- Full gate (assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug): BUILD SUCCESSFUL, log /tmp/TASK-123/gate.log.
- Not tested: real notification delivery on a device (no emulator by instruction). Settings label "On the day" for 0 is unchanged: the notice is posted on the day the holiday begins (its eve).

Handover: backlog/handover/TASK-123.md (Shushan Purim in the Diaspora, Yom Tov after Shabbat starting at nightfall, the daily run having no fixed time).

CI run 50877575466 passed on master (d40cfd00097343cebd317a6d14c8e80b042abddd).
<!-- SECTION:NOTES:END -->
