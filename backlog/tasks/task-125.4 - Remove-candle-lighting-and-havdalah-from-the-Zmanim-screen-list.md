---
id: TASK-125.4
title: Remove candle lighting and havdalah from the Zmanim screen list
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T13:41:51Z'
updated_date: '2026-12-21T19:07:14Z'
labels:
  - zmanim
  - candle-lighting
dependencies: []
parent_task_id: TASK-125
priority: medium
ordinal: 142000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Part of TASK-125.

TASK-57.2 already removed candle lighting and havdalah from Settings → Halachic times, the day sheet's selected times and the Zmanim widget, and `parseSelectedZmanim` drops saved keys. The full Zmanim screen (`ZmanimRepository.getZmanim`, Evening group) still lists both.

- `getZmanim` stops adding the two rows.
- `CANDLE_LIGHTING` and `HAVDALAH` leave `ZMAN_NAMES` but stay as names for key times. `DAY_CARD_TIMES` stays for the existing migration.
- Havdalah goes too: it is the same 8.5° nightfall as the Tzeit hakochavim row.
- The agenda's `openItem` for candle lighting, Shabbat and havdalah goes to `onShowDay(date)` (the day with its Shabbat card) instead of the Zmanim screen.
- Move the candle and havdalah assertions to `getShabbatInfo` in `HolyDayTransitionsTest` (around lines 181–192) and `ZmanimHighLatitudeTest` (around 77 and 122).
- Check `DisplayCityZmanimTest`, `DayChipsTest`, `ZmanNamesTest`, `AgendaTapTest` and `DayInfoReport` (line 229).

This is independent of the other subtasks and can go first.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The Zmanim screen no longer lists candle lighting or havdalah on any day
- [ ] #2 Tapping a candle-lighting, Shabbat or havdalah agenda item opens that day's sheet
- [ ] #3 Tests moved or updated; the Shabbat card, chips, widget and reminders unchanged
<!-- AC:END -->
