---
id: TASK-125.4
title: Remove candle lighting and havdalah from the Zmanim screen list
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T13:41:51Z'
updated_date: '2026-12-21T19:30:40Z'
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
- [x] #1 The Zmanim screen no longer lists candle lighting or havdalah on any day
- [x] #2 Tapping a candle-lighting, Shabbat or havdalah agenda item opens that day's sheet
- [x] #3 Tests moved or updated; the Shabbat card, chips, widget and reminders unchanged
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. ZmanimRepository.getZmanim: drop the candle-lighting and havdalah rows; drop its now-unused candleLightingOffset/inIsrael parameters (and the getShabbatInfo call) and update callers (ZmanimViewModel, DayDetailViewModel, WidgetZmanim, DayInfoReport, tests).
2. ZMAN_NAMES loses CANDLE_LIGHTING and HAVDALAH; they stay as ZmanNames for day-card key times. DAY_CARD_TIMES stays for the parseSelectedZmanim migration; SELECTABLE_ZMAN_NAMES becomes ZMAN_NAMES.
3. AgendaScreen.openItem: CandleLighting, Shabbat and Havdalah go to onShowDay(date).
4. Tests: move HolyDayTransitionsTest and ZmanimHighLatitudeTest candle/havdalah assertions to getShabbatInfo; add a getZmanim test that no day lists them; update AgendaTapTest, ZmanNamesTest, TerminologyTest, DisplayCityZmanimTest, DayChipsTest, others as needed.
5. Verify: unit tests, dayinfo text + --render zmanim,agenda,daysheet for 2026-12-25 Jerusalem and 2027-04-21/22 New York (before/after in /tmp/TASK-125.4/), re-record affected Roborazzi baselines, full gate.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implemented on branch task-125.4-zmanim-no-candles.

- getZmanim(date, location) no longer adds candle lighting or havdalah; its unused candleLightingOffset/inIsrael parameters are gone (callers: ZmanimViewModel, DayDetailViewModel, WidgetZmanim, DayInfoReport, tests).
- ZMAN_NAMES drops CANDLE_LIGHTING and HAVDALAH (they stay as names for day-card key times); DAY_CARD_TIMES kept for the parseSelectedZmanim migration; SELECTABLE_ZMAN_NAMES = ZMAN_NAMES.
- Agenda openItem: CandleLighting, Shabbat and Havdalah go to onShowDay(date) (Month on that day, with its Shabbat card). onShowZmanim remains for the day panel's all-zmanim link.
- Tests: HolyDayTransitionsTest second-day-Pesach rules now on getShabbatInfo, plus a 400-day NY/Jerusalem check that getZmanim never lists them; ZmanimHighLatitudeTest list assertions dropped (getShabbatInfo already covers them); ZmanNamesTest Friday and Shabbat both equal ZMAN_NAMES; AgendaTapTest and AgendaTwoPaneSelectionTest expect the day (two-pane: Month opens on Friday 20 Nov with the candle-lighting card).

Verification:
- dayinfo text before/after: /tmp/TASK-125.4/{before,after}/{jerusalem,newyork}.txt (2026-12-25/26 Jerusalem, 2027-04-21/22 New York, --all-zmanim). The only differences are the Candle lighting/Havdalah rows gone from the Times list; cards, Tonight line, reminders identical.
- Renders (zmanim, agenda, daysheet): /tmp/TASK-125.4/{before,after}/*.png, all byte-identical (agenda and day sheet unchanged; default zmanim render is cropped above Evening, see handover). Full-height zmanim: /tmp/TASK-125.4/after-tall/*_400x1500.png show Evening = Shkia, Tzeit hakochavim only.
- No Roborazzi baseline changed.
- Full gate (assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug): BUILD SUCCESSFUL, 1317 tests, 0 failures. Log /tmp/TASK-125.4/gate.log.

Handover: backlog/handover/TASK-125.4.md (one draft: dayinfo zmanim render cropped).

CI run 50879897399 passed on master (39e9f14d2213920cb461d46b553b981d533f87da).
<!-- SECTION:NOTES:END -->
