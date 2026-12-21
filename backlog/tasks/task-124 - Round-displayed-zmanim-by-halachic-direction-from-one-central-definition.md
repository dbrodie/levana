---
id: TASK-124
title: Round displayed zmanim by halachic direction from one central definition
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T13:35:26Z'
updated_date: '2026-12-21T20:48:39Z'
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
- [ ] #1 Every ZmanName declares a TimeRounding (no default); candle lighting's direction depends on whether it waits for nightfall
- [ ] #2 Zmanim screen, day sheet, Tonight card, month chips, agenda, all widgets, notifications and dayinfo format zmanim through the single central function in ClockTime.kt
- [ ] #3 LATER times with non-zero seconds show the next minute, EARLIER times truncate, times exactly on :00 never move
- [ ] #4 Rounding is done on the zoned instant; DST gaps and 23:59:30 -> 00:00 are pinned by tests
- [ ] #5 Alarm instants and Next/past logic still use exact times; existing alarm tests pass unchanged
- [ ] #6 ClockFormatGuardTest fails on any HH:mm-style formatter outside ClockTime.kt
- [ ] #7 12/24-hour, Hebrew-locale and RTL output unchanged apart from the minute; affected Roborazzi baselines re-recorded and reviewed
- [ ] #8 The owner has confirmed or changed the * rows of the rounding table before implementation
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner said 'do TASK-124' on 2026-12-21 after the recommended directions were presented, so the starred rows go ahead as recommended. Queued after TASK-122, 123 and 125.2 so it adapts to their new times rather than conflicting.
<!-- SECTION:NOTES:END -->
