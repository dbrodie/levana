---
id: TASK-124
title: Round displayed zmanim by halachic direction from one central definition
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T13:35:26Z'
updated_date: '2026-12-21T21:30:53Z'
labels:
  - zmanim
  - halacha
  - ui
  - notifications
  - widgets
dependencies: []
priority: medium
ordinal: 137000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-121 halachic review, finding 6 (both reviewers). Every time is truncated to HH:mm (`ui/ClockTime.kt`), so times that open something show up to 59 s early:
- Jerusalem havdalah 17:21:52 shows 17:21, where every source shows 17:22.
- New York, 12 Sep 2026, lighting after nightfall at 19:50:55 shows 19:50.
- Mincha gedolah 12:26:58 shows 12:26.

## KosherJava
It has no display rounding, in 2.5.0 or in 3.x. `ZmanimFormatter` only chooses whether seconds and milliseconds are printed, and truncates through `SimpleDateFormat`/`DateTimeFormatter`. Levana formats through java.time and Compose anyway, so KosherJava's formatter is not used.

For comparison:
- Hebcal floors candle lighting and rounds every other time to the nearest minute (`zmanim.js` `roundTime`).
- MyZmanim: "Sunrise, Earliest Talis, Earliest Mincha, Plag HaMincha, and Nightfall (all opinions) were rounded later… All other Zmanim times have been rounded earlier" (https://www.myzmanim.com/read/accuracy.aspx).

## Central design (one definition, not spread across the app)
- `enum class TimeRounding { EARLIER, LATER }` in `domain/model`.
  - EARLIER truncates to the minute.
  - LATER moves up to the next minute unless seconds and nanoseconds are exactly zero.
- `ZmanName` (`domain/model/ZmanName.kt`) gets a **required** `rounding`, with no default. It is set once on each constant in `ZmanimRepository`'s companion, so a new zman can't compile without choosing a direction.
- `ZmanClock(exact, rounding)` carries the exact time (a `ZonedDateTime` where the date matters) together with its direction. It replaces `LocalTime?` in:
  - `ZmanTime`, `KeyTime`, `DayChip.Time`
  - `ShabbatInfo` candle lighting and havdalah. The candle-lighting direction comes from `lightsAfterNightfall`: before sunset EARLIER, after nightfall LATER.
  - `ObservanceEnd`, `getFastTimes`, `LaterCandleLighting`
  - the reminder payloads and the widget rows and snapshots
- **One** rounding function, `ZmanClock.shown()`, and **one** zman formatter, both in `ui/ClockTime.kt`. They are used by every surface:
  - the Zmanim screen, day sheet, Tonight card, month chips and agenda
  - all widgets
  - notification text
  - `dayinfo`
- The formatter wraps the existing 12/24-hour, Hebrew-isolate and marker code. `formatClockTime(LocalTime)` stays, for exact civil times only: events, settings and the molad.
- Seconds are not lost upstream: `ZmanimRepository.toLocalTime`, `getObservanceEnd` and `ReminderAlarmPlan` keep nanoseconds. So rounding is purely at presentation.
- Exact instants are unchanged for:
  - alarms (`candleLightingAt`, triggers, `expiresAt`)
  - the Next/past logic. A deadline shown as 9:14 stays "Next" until 9:14:40, which errs on the strict side.
- Round the zoned instant, so a DST gap and 23:59:30 → 00:00 come out right.

## Rounding table
Items marked with * were owner questions; the defaults below are the recommendations, until the owner says otherwise.

| Time | Direction | Why |
|---|---|---|
| Alot hashachar * | EARLIER | It is also the start of minor fasts, a deadline for eating; MyZmanim rounds it earlier |
| Misheyakir | LATER | Earliest tallit |
| Netz * | LATER | Earliest Amidah; MyZmanim |
| Sof zman Shema and tefillah, MGA and GRA | EARLIER | Deadlines |
| Chatzot hayom * | EARLIER | MyZmanim "all other" |
| Mincha gedolah | LATER | Earliest mincha |
| Mincha ketanah * | EARLIER | MyZmanim "all other" |
| Plag hamincha | LATER | MyZmanim |
| Candle lighting before sunset | EARLIER | Hebcal floors it |
| Candle lighting after nightfall | LATER | Waits for tzeit |
| Shkia, also the start of Tisha B'Av | EARLIER | Deadline |
| Tzeit, havdalah, Shabbat and Yom Tov end, fast end * | LATER | MyZmanim "Nightfall"; stricter than Hebcal's nearest minute |
| Minor fast start | EARLIER | Deadline for eating |
| Chatzot halaylah * | EARLIER | Deadline for the night Shema and the afikoman |
| Molad, reminder times set by the user, device events, alarm triggers | exact | Not zmanim |

Reminder text ("Candle lighting at 16:27") uses the same rounded time as the screen *.

## Call sites
From the investigation; the line numbers are from master at 685306d5:
- `ui/ClockTime.kt` 15–17, 36–44, 112–127, 134–142
- `notifications/NotificationTexts.kt` 43, used at 62, 67, 70, 92, 129 and 132
- Widgets: `widget/WidgetCommon.kt` 74–77, `widget/ZmanimWidget.kt` 118, `widget/TodayWidget.kt` 120, 130, 138, 140 and 276–287
- Screens: `ui/zmanim/ZmanimScreen.kt` 58 and 99, `ui/daydetail/DayDetailScreen.kt` 412 and 444, `ui/calendar/DayChipView.kt` 73–74, `ui/agenda/AgendaScreen.kt` 664
- Producers:
  - `data/ZmanimRepository.kt` 42–51, 177–182, 241–272 and 307–314, plus the companion constants
  - `ui/daydetail/DayCards.kt` 31–32 and 92
  - `notifications/ReminderAlarmPlan.kt` 96–111, 264–268 and 293–299
  - the widget snapshots
- `dayinfo`: `app/src/test/.../tools/DayInfoReport.kt` 180, 232, 330 and 337. The alarm trigger at 291 stays exact.

## Tests
- `TimeRoundingTest`:
  - :00 never moves
  - 17:21:52 rounds LATER to 17:22 and EARLIER to 17:21
  - 19:50:55 after nightfall shows 19:51
  - 23:59:30 rounds LATER to 00:00
  - the DST gap
  - a remainder of nanoseconds only
  - 12/24-hour and Hebrew output otherwise unchanged
- `ZmanRoundingTableTest` pins every `ZMAN_NAMES` entry to the table.
- Repository and notification tests: Jerusalem havdalah 17:22; NY 12 Sep 2026 lighting 19:51.
- `ClockFormatGuardTest`, modelled on `ui/icons/IconMapGuardTest.kt`. It fails on any HH:mm, `ofLocalizedTime` or `DateFormat.getTimeFormat` formatter in `ui/`, `widget/` or `notifications/` outside `ClockTime.kt`, with a self-test.
- Roborazzi: re-record `DayPanelScreenshotTest` and the `DayCellStatesScreenshotTest` variants that use the real repository, and review the digit changes.

The investigation's scratch files are in /tmp/rounding/: the KosherJava and Hebcal sources.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every ZmanName declares a TimeRounding (no default); candle lighting's direction depends on whether it waits for nightfall
- [x] #2 Zmanim screen, day sheet, Tonight card, month chips, agenda, all widgets, notifications and dayinfo format zmanim through the single central function in ClockTime.kt
- [x] #3 LATER times with non-zero seconds show the next minute, EARLIER times truncate, times exactly on :00 never move
- [x] #4 Rounding is done on the zoned instant; DST gaps and 23:59:30 -> 00:00 are pinned by tests
- [x] #5 Alarm instants and Next/past logic still use exact times; existing alarm tests pass unchanged
- [x] #6 ClockFormatGuardTest fails on any HH:mm-style formatter outside ClockTime.kt
- [x] #7 12/24-hour, Hebrew-locale and RTL output unchanged apart from the minute; affected Roborazzi baselines re-recorded and reviewed
- [x] #8 The owner has confirmed or changed the * rows of the rounding table before implementation
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Re-surveyed on master 8c29f3c2 (after TASK-122/123/125.x/126).

1. domain/model/ZmanClock.kt: enum TimeRounding { EARLIER, LATER }; data class ZmanClock(exact: ZonedDateTime, rounding) with exactTime (LocalTime, for ordering/Next-past only), inZone(zone), encode()/decode() for alarm extras (decode also accepts a bare LocalTime from alarms set by older versions -> EARLIER, the old truncation).
2. ZmanName(english, hebrew, rounding) with no default; every constant in ZmanimRepository's companion sets it (table below). CandleLightingBasis.rounding: BeforeSunset EARLIER, AtPlag LATER (earliest time to light, like plag itself), AfterNightfall LATER.
3. Producers in ZmanimRepository keep the exact zoned instant (seconds and nanos): getZmanim (ZmanTime.time: ZmanClock?), getShabbatInfo (candleLightingTime/havdalahTime: ZmanClock?; candle direction from its basis), getObservanceEnd (ObservanceEnd.time: ZmanClock?), getFastTimes (start EARLIER: alot or Tisha B'Av sunset; end LATER), getTzaitTime. Instants for alarms (getCandleLightingInstant, getTzaitInstant, getObservanceStart, getSunriseInstant) unchanged. New getCandleLighting(date, ...) : ZmanClock? for the reminder plan.
4. Carriers switched from LocalTime/ZonedDateTime to ZmanClock: KeyTime.time, DayChip.Time.time, HebrewDay candle/havdalah, AgendaItem CandleLighting/Shabbat.havdalah/Havdalah (sort still by exact time), widget DatedZman/NextZman/ShabbatTimes/Zmanim widget rows, ReminderAlarm.CandleLighting.candleLightingTime, LaterCandleLighting.time, FastReminder start/end, Intent extras (ZmanClock.encode). zmanInstant and the widget's selectedZmanimOn use the exact instant instead of the NIGHT-before-noon heuristic.
5. ui/ClockTime.kt: ZmanClock.shown() (the one rounding function, on the zoned instant: EARLIER truncates, LATER adds a minute unless sec and nanos are 0, via plusMinutes on the instant time-line so DST gaps and 23:59:30 -> 00:00 work), formatZmanTime/zmanTimeFormat(context)/currentZmanTimeFormat() and the compact chip variant, wrapping formatClockTime. formatClockTime(LocalTime) stays for exact civil times (events, settings, molad, alarm triggers in dayinfo).
6. Every surface formats zmanim through those: Zmanim screen, day sheet key times and rows, Tonight card, month chips, agenda, Zmanim and Today widgets (day labels from the shown date), notification texts (havdalah weekday from the shown date), dayinfo (--seconds still prints exact).
7. Tests: TimeRoundingTest, ZmanRoundingTableTest, repository/notification tests (Jerusalem havdalah 17:22, NY 2026-09-12 lighting 19:51), ClockFormatGuardTest (+ self-test), update existing tests for the type change; Roborazzi re-record only failing baselines and review.
8. Verify: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug; dayinfo evidence in /tmp/TASK-124/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner said 'do TASK-124' on 2026-12-21 after the recommended directions were presented, so the starred rows go ahead as recommended. Queued after TASK-122, 123 and 125.2 so it adapts to their new times rather than conflicting.

AC #8: the owner said 'do TASK-124' after the recommended directions were presented, so the starred rows go ahead as recommended. Candle lighting at plag rounds LATER (the earliest time to light, like plag itself); before sunset EARLIER; after nightfall LATER.

Implementation (TASK-124):
- domain/model/ZmanClock.kt: TimeRounding { EARLIER, LATER } and ZmanClock(exact: ZonedDateTime, rounding), with exactTime (ordering only), inZone, encode/decode for alarm extras (an old alarm's bare wall time decodes as EARLIER, the old truncation).
- ZmanName(english, hebrew, rounding) with no default; every constant in ZmanimRepository's companion sets it per the table. CandleLightingBasis.rounding: BeforeSunset EARLIER, AtPlag LATER (earliest time to light, like plag itself), AfterNightfall LATER. CANDLE_LIGHTING's own EARLIER is only the usual case; its clocks take the basis's direction.
- ZmanimRepository keeps the exact instant (seconds, nanos, civil date) in every ZmanClock it returns: getZmanim, getShabbatInfo, getObservanceEnd, getFastTimes (start EARLIER: alot / Tisha B'Av sunset; end LATER), new getCandleLighting (for the reminder plan and the Today widget). Alarm instants (getCandleLightingInstant, getTzaitInstant, getObservanceStart, getSunriseInstant) unchanged; getTzaitTime stays an exact LocalTime (only tests use it).
- Carriers now ZmanClock: ZmanTime.time, KeyTime.time, DayChip.Time, HebrewDay candle/havdalah, AgendaItem CandleLighting/Havdalah (.clock) and Shabbat.havdalah (agenda sort still by exact time), widget DatedZman/NextZman/ShabbatTimes/ZmanimWidgetRow, ReminderAlarm.CandleLighting.candleLightingTime (device zone), LaterCandleLighting.time, FastReminder, ObservanceEnd.time, the candle/end Intent extras.
- ui/ClockTime.kt: ZmanClock.shown() is the one rounding (on the zoned instant; LATER adds a minute via plusMinutes on the instant time-line); formatZmanTime / zmanTimeFormat / currentZmanTimeFormat / formatCompactZmanTime / currentCompactZmanTimeFormat wrap formatClockTime. formatClockTime(LocalTime) remains for exact civil times (device events, settings, molad, alarm triggers in dayinfo).
- Surfaces: Zmanim screen, day sheet key times and rows, Tonight card, month chips (compact and content description), agenda, Zmanim and Today widgets (the day label is the shown minute's day), notifications (a havdalah rounded past midnight names the day it is shown on), dayinfo (--seconds still prints exact).
- Next/past and the widget's next zman use the exact instant (zmanInstant now reads it directly, replacing the night-before-noon heuristic). A LATER row therefore turns past up to 59 s before its shown minute, and an EARLIER one stays Next up to 59 s after, as the design accepts.

Verification (tested commit recorded at the end of these notes):
- set -a && . ./.env && set +a && ./gradlew ... :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug: BUILD SUCCESSFUL; 1381 unit tests, 0 failed, 9 skipped (log /tmp/TASK-124/gate.txt).
- New tests: ui/TimeRoundingTest (:00 never moves; 17:21:52 LATER 17:22 / EARLIER 17:21; 19:50:55 -> 19:51; 23:59:30 -> 00:00 next day; New York DST gap 01:59:30 -> 03:00 and fall-back overlap; nanosecond-only remainder; 12/24-hour, Hebrew isolates and compact format; ZmanClock encode/decode incl. legacy extra), data/ZmanRoundingTableTest (every ZMAN_NAMES entry and the day-card names pinned to the table; repository carries each direction; Jerusalem havdalah 26 Dec 2026 17:21:52 -> 17:22, NY 12 Sep 2026 lighting 19:50:5x -> 19:51, London 10 Tevet fast end 16:41:xx -> 16:42), ui/ClockFormatGuardTest (HH:mm-style patterns, ofLocalized(Date)Time, DateFormat.getTimeFormat etc. outside ClockTime.kt in ui/, widget/, notifications/, with a self-test), NotificationTextsTest additions (havdalah 17:22 and Saturday-night lighting 19:51 from the repository; fast begins earlier / ends later; havdalah rounded past midnight names Sunday).
- Existing tests: alarm instants, triggers and expiries unchanged; tests were only adapted to the type (exactTime / exact accessors, asZman() for hand-built times). Expected text changed only where a LATER time moved a minute: DayInfoReportTest (Jerusalem havdalah 17:18 -> 17:19, 10 Tevet end 17:11 -> 17:12, Tisha B'Av 2029 end 20:15 -> 20:16 and tzeit 20:22 -> 20:23, NY Rosh Hashanah lighting 7:50 -> 7:51 PM and end 7:49 -> 7:50 PM, NY havdalah 21:21 -> 21:22), PostMidnightHavdalahTest (St Petersburg 12:13 -> 12:14 AM), ReminderAlarmSchedulingTest (extras now ZmanClock.encode()).
- Roborazzi: 93 baselines re-recorded, all in AgendaScreenshotTest, AppShellScreenshotTest, DatePickerScreenshotTest, DayPanelScreenshotTest, FoldableLargeTextScreenshotTest, FoldableScreenshotTest, ForcedThemeScreenshotTest, ListDetailScreenshotTest and SixRowMonthScreenshotTest. Each was pixel-diffed against master's PNG: every one differs only in 1-7 digit-sized regions (max 18x22 px), no layout shift, none unchanged (list with regions: /tmp/TASK-124/baselines-changed.txt). Reviewed compare images: day_panel_friday (Netz 7:20->7:21, Tzeit 5:24->5:25; candle 4:21, Shema, Shkia unchanged), app_zmanim_he_dark (Misheyakir, Netz, Mincha gedolah, Plag +1; Alot, Shema, Tefillah, Chatzot, Mincha ketanah unchanged; RTL layout identical), day_panel_tisha_bav_eve (fast begins 7:59 unchanged, ends 8:34->8:35), app_calendar_en_light (havdalah chips 5:22->5:23 etc., candle chips unchanged). Only 66 failed on the first verify: tests that capture several images stop at their first mismatch, so 27 more surfaced after recording (see handover).
- dayinfo (/tmp/TASK-124/dayinfo-evidence.txt, seconds in /tmp/TASK-124/seconds-evidence.txt, renders in /tmp/TASK-124/render/): Jerusalem 2026-12-26 Havdalah 17:22 (17:21:52), Tzeit 17:22; New York 2026-09-12 "Shabbat | Candle lighting 19:51", basis after nightfall (19:50:55), and Friday's reminder "Candle lighting at 18:53 · Candle lighting Saturday night 19:51 · Yom Tov ends Sunday 19:50"; London 2026-12-20 10 Tevet "Fast begins 06:11 | Fast ends 16:42". Renders daysheet_2026-12-26_jerusalem_en.png, daysheet_2026-09-12_new-york_en.png, daysheet_2026-12-20_london_en.png show the same.
- Limitations: no emulator run. Today and Zmanim widgets on a launcher, and posted notifications, are covered by unit tests of their snapshot and text code, not by renders (dayinfo renders only the Month widget). A candle-lighting alarm set by the previous version still shows its truncated minute until the alarms are rebuilt.

Tested commit: 9cb64f18 on task-124-rounding (the gate, verifyRoborazziDebug and the dayinfo runs above ran on this tree before it was committed; no code changed after).

CI run 50902319996 passed on master (2512ab5006b1d58a6852a39df994a4495152539d).
<!-- SECTION:NOTES:END -->
