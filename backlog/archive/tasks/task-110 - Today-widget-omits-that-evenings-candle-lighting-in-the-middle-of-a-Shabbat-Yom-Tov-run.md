---
id: TASK-110
title: >-
  Today widget omits that evening's candle lighting in the middle of a Shabbat /
  Yom Tov run
status: To Do
assignee: []
created_date: '2026-12-17T19:38:53Z'
updated_date: '2026-12-18T06:51:36Z'
labels:
  - bug
  - widget
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.4.10 (owner's edge-case check, AC #6). Code reading only; not reproduced on a device.

`TodayWidgetSnapshots.shabbatTimes()` (`widget/TodayWidgetSnapshot.kt:79-108`) picks the run of consecutive holy days whose havdalah is today or later, and shows the run's **first** candle lighting (the first evening with candles that isn't preceded by one) with the run's final havdalah. In the middle of a run, the candles lit that evening from an existing flame are never shown:

- Saturday before Yom Tov, e.g. New York Sat 2029-05-19 (Shavuot from Saturday night): the widget shows "Candle lighting Fri 7:5x · Havdalah Mon 9:00 PM"; the Yom Tov candle lighting that night (8:58 PM, tzeit) is missing, and the candle lighting shown is already past. Same for Rosh Hashanah on Sunday (Sat 2026-09-12), Sukkot / Shemini Atzeret starting Saturday night (2026-10-03, 2027-10-16, 2030-10-12), Pesach 2029-03-31.
- First day of a two-day Yom Tov, e.g. New York Tue 2028-04-11 (Pesach day 1): shows Monday's lighting, not that night's lighting at tzeit (8:13 PM).

The data layer has the right value: `ZmanimRepository.getShabbatInfo(date)` / `getCandleLightingInstant(date)` give that evening's lighting (nightfall) and no havdalah (verified for 2026–2030 in TASK-57.4.10's notes). The day sheet, Agenda and reminders already show it.

Proposal: when today is itself a holy day and candles are lit again tonight, show tonight's candle lighting (dated today) instead of the run's first one; keep the final havdalah. Add unit tests for the dates above in Diaspora and Israel modes.
<!-- SECTION:DESCRIPTION:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Folded into TASK-57.21.2 (owner, 2026-12-18); archived.
<!-- SECTION:NOTES:END -->
