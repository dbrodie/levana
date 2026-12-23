---
id: TASK-57.21.2
title: 'Today widget: the right candle lighting and Havdalah on Shabbat and Yom Tov'
status: To Do
assignee: []
created_date: '2026-12-18T06:51:24Z'
updated_date: '2026-12-21T14:53:36Z'
labels:
  - widget
  - bug
dependencies: []
parent_task_id: TASK-57.21
ordinal: 129000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner (2026-12-18): fold W1, TASK-110 and DRAFT-2 into one subtask of TASK-57.21. Not started yet.

From TASK-57.21 W1: on Shabbat the widget shows Friday's (already past) candle lighting. Reviewer suggestion: after candle lighting has passed show what comes next; on Shabbat show Havdalah prominently.

From TASK-110 (archived into this task):
Found during TASK-57.4.10 (owner's edge-case check, AC #6). Code reading only; not reproduced on a device.

`TodayWidgetSnapshots.shabbatTimes()` (`widget/TodayWidgetSnapshot.kt:79-108`) picks the run of consecutive holy days whose havdalah is today or later, and shows the run's **first** candle lighting (the first evening with candles that isn't preceded by one) with the run's final havdalah. In the middle of a run, the candles lit that evening from an existing flame are never shown:

- Saturday before Yom Tov, e.g. New York Sat 2029-05-19 (Shavuot from Saturday night): the widget shows "Candle lighting Fri 7:5x · Havdalah Mon 9:00 PM"; the Yom Tov candle lighting that night (8:58 PM, tzeit) is missing, and the candle lighting shown is already past. Same for Rosh Hashanah on Sunday (Sat 2026-09-12), Sukkot / Shemini Atzeret starting Saturday night (2026-10-03, 2027-10-16, 2030-10-12), Pesach 2029-03-31.
- First day of a two-day Yom Tov, e.g. New York Tue 2028-04-11 (Pesach day 1): shows Monday's lighting, not that night's lighting at tzeit (8:13 PM).

The data layer has the right value: `ZmanimRepository.getShabbatInfo(date)` / `getCandleLightingInstant(date)` give that evening's lighting (nightfall) and no havdalah (verified for 2026–2030 in TASK-57.4.10's notes). The day sheet, Agenda and reminders already show it.

Proposal: when today is itself a holy day and candles are lit again tonight, show tonight's candle lighting (dated today) instead of the run's first one; keep the final havdalah. Add unit tests for the dates above in Diaspora and Israel modes.

From DRAFT-2 (archived into this task):
Found during TASK-57.2. Candle lighting and Havdalah are no longer selectable zmanim (owner decision, TASK-57.2 point 4); parseSelectedZmanim now drops them from saved selections. The Zmanim and Today widgets list the user's selection (WidgetZmanim.selectedZmanimOn), so users who had selected them lose those rows in the widgets, and nextSelectedZman no longer counts them. Decide whether widgets should show the day's candle lighting / havdalah on their own (as the day card does) or whether the change is acceptable. Reference: TASK-57.2.

Process: design first against specs/DESIGN.md, 2–3 options rendered on the JVM (`scripts/dayinfo --render widgets` and the widget screenshot tests draw only the Month widget today, so add the Today widget to them first), the owner picks via AskUserQuestion, then implement. Re-record the widget screenshot baselines, run the full gate, and verify on one emulator with the widget placed on the home screen (EN + HE, light/dark). Label store-listing if the widget appears in store screenshots or the walkthrough.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 On Friday before candle lighting, on Shabbat/Yom Tov, and in the middle of a Shabbat→Yom Tov or two-day Yom Tov run, the widget shows the correct next candle lighting and Havdalah (unit tests for the TASK-110 dates, Diaspora and Israel)
- [ ] #2 Candle lighting / Havdalah appear on the relevant days regardless of the user's zman selection (DRAFT-2), as the owner decides
- [ ] #3 Checked against specs/DESIGN.md with renders; baselines re-recorded
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-127 (dayinfo --render), unconfirmed on a device: rendered with the widget's own provideGlance at exactly the FULL breakpoint (250×110 dp), the Today widget's content needs about 175 dp of height. The next-zman time is cut in half and the Shabbat row is hidden; at 250×200 it fits. Evidence: /tmp/task-127/evidence/widget-today_2026-12-25_new-york_en.png and widget-today-tall_….png. Check on a device at the smallest full size (4×2 on a small grid). If it clips there, raise the FULL height or add a middle size without the Shabbat row. Once settled, add documented launcher sizes to dayinfo --render widgets.
<!-- SECTION:NOTES:END -->
