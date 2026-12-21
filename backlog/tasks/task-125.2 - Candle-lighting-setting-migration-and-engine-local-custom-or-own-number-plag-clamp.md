---
id: TASK-125.2
title: >-
  Candle-lighting setting, migration and engine (local custom or own number,
  plag clamp)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T13:41:50Z'
updated_date: '2026-12-21T19:24:06Z'
labels:
  - zmanim
  - candle-lighting
dependencies:
  - TASK-125.1
parent_task_id: TASK-125
priority: high
ordinal: 140000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Part of TASK-125 (read the parent for the design).

- Replace `candleLightingOffset: Double` with `CandleLightingSetting { LocalCustom; Own(minutes) }` (`UserPreferences.kt`, `PreferencesRepository.kt`).
- **DataStore migration:** a missing key or exactly 18.0 becomes LocalCustom; any other value becomes Own(value). Write a new `candle_lighting_mode` key.
- `ZmanimRepository.getShabbatInfo`, `getCandleLightingInstant` and `getZmanim` take the setting and resolve the minutes per location through `CandleLightingCustoms`.
- **Plag clamp:** the time is the later of (sunset − minutes) and plag hamincha.
- `ShabbatInfo` gains the minutes and a basis: `BeforeSunset(n)`, `AtPlag` or `AfterNightfall`.
- **Call sites:** `DayDetailViewModel`, `CalendarViewModel`, `AgendaRepository`, `ZmanimViewModel`, `WidgetZmanim`, `WidgetRefreshing`, `TodayWidgetSnapshot` and `ReminderAlarmPlan`, plus `tools/DayInfoReport` and `scripts/dayinfo --set`.
- Update `PROJECT_SPEC.md` (line 17 says the default is 18).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Jerusalem Friday 2026-12-25 shows 16:01 by default on the day sheet, month chip, agenda, Today widget and reminder (dayinfo confirms)
- [ ] #2 Migration: 18 or unset becomes LocalCustom, any other value becomes Own and is kept; tested
- [ ] #3 London with own 60 on a winter Friday shows plag hamincha with basis AtPlag; tested
- [ ] #4 Notification and alarm tests updated; PROJECT_SPEC updated
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-125.1 (in scope here): two bundled GeoNames places sit outside their city's boundary because of GeoNames coordinate errors.
- Ir Gannim (GeoNames 294649, 31.750, 35.150) is about 2.2 km west of the real neighbourhood (OSM about 31.7557, 35.1731), so it gets 20 instead of Jerusalem's 40.
- Qiryat HaTekhniyyon (GeoNames 293839, 32.777, 35.033) is about 260 m outside Haifa, so it gets 20 instead of 30.

Fix both with coordinate overrides in the GeoNames build (scripts/geonames/, step 5 'Coordinates'). Check the other Jerusalem neighbourhoods with no population for the same error. Repro: /tmp/TASK-125.1/scratch/classify.py.
<!-- SECTION:NOTES:END -->
