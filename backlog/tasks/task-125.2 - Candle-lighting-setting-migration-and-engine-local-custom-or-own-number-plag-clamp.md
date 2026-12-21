---
id: TASK-125.2
title: >-
  Candle-lighting setting, migration and engine (local custom or own number,
  plag clamp)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T13:41:50Z'
updated_date: '2026-12-21T19:56:30Z'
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
- [x] #1 Jerusalem Friday 2026-12-25 shows 16:01 by default on the day sheet, month chip, agenda, Today widget and reminder (dayinfo confirms)
- [x] #2 Migration: 18 or unset becomes LocalCustom, any other value becomes Own and is kept; tested
- [x] #3 London with own 60 on a winter Friday shows plag hamincha with basis AtPlag; tested
- [x] #4 Notification and alarm tests updated; PROJECT_SPEC updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Model: CandleLightingSetting { LocalCustom; Own(minutes: Int) } in UserPreferences.kt replaces candleLightingOffset; CandleLightingBasis { BeforeSunset(n); AtPlag; AfterNightfall } and ShabbatInfo.candleLightingMinutes/candleLightingBasis; domain/candle helper resolving a setting's minutes at a location through CandleLightingCustoms.
2. Storage: new string key candle_lighting_mode (LOCAL_CUSTOM/OWN); own minutes stay in candle_lighting_offset. Self-contained CandleLightingModeMigration (own object, own test) added to produceMigrations: runs while candle_lighting_mode is absent; missing or 18.0 -> LOCAL_CUSTOM, anything else -> OWN with the value kept. saveCandleLightingSetting replaces saveCandleLightingOffset.
3. Engine (ZmanimRepository): getShabbatInfo / getCandleLightingInstant take the setting; minutes per place; before-sunset time = max(sunset - minutes, plag hamincha GRA); basis BeforeSunset/AtPlag/AfterNightfall. getZmanim no longer has candle lighting (TASK-125.4), so no change there.
4. Call sites: DayDetailViewModel, CalendarViewModel (withEveningTimes), AgendaRepository, WidgetRefreshing settings, TodayWidgetSnapshot, ReminderAlarmPlan, NotificationAlarmRebuilder AlarmSettings; Settings screen keeps the old slider as an interim bridge (slider value saved as Own; 125.3 replaces it). ZmanimViewModel needs nothing after 125.4.
5. Tools: DayInfoReport/DayInfoRender read and print the setting; --set candleLighting=local|N (and --offset N -> own).
6. GeoNames coordinate overrides (step 5) for Ir Gannim 294649 and Qiryat HaTekhniyyon 293839, a new coordinate_overrides.tsv with sources; check other unpopulated Jerusalem neighbourhoods; rebuild asset; python + Kotlin tests.
7. Tests: migration, resolver use per place (Jerusalem 40 / Haifa 30 / Tel Aviv 20 / NY 18), plag clamp London own 60, basis, after-nightfall; update notification/alarm tests; re-record affected Roborazzi baselines.
8. PROJECT_SPEC line 17; README dayinfo docs.
9. Evidence under /tmp/TASK-125.2/ (dayinfo text, --all-reminders, renders).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-125.1 (in scope here): two bundled GeoNames places sit outside their city's boundary because of GeoNames coordinate errors.
- Ir Gannim (GeoNames 294649, 31.750, 35.150) is about 2.2 km west of the real neighbourhood (OSM about 31.7557, 35.1731), so it gets 20 instead of Jerusalem's 40.
- Qiryat HaTekhniyyon (GeoNames 293839, 32.777, 35.033) is about 260 m outside Haifa, so it gets 20 instead of 30.

Fix both with coordinate overrides in the GeoNames build (scripts/geonames/, step 5 'Coordinates'). Check the other Jerusalem neighbourhoods with no population for the same error. Repro: /tmp/TASK-125.1/scratch/classify.py.

## Implementation (TASK-125.2)
- Model: `CandleLightingSetting { LocalCustom; Own(minutes: Int) }` (UserPreferences.candleLighting, default LocalCustom) replaces candleLightingOffset. `ShabbatInfo` gains `candleLightingMinutes` and `candleLightingBasis` (`CandleLightingBasis.BeforeSunset(n) | AtPlag | AfterNightfall`, null when no candles). `CandleLightingSetting.minutesAt(location)` (domain/candle/CandleLightingMinutes.kt) resolves the minutes through CandleLightingCustoms.
- Storage (data/CandleLightingPreference.kt, self-contained): new key `candle_lighting_mode` (LOCAL_CUSTOM / OWN); the own number stays in `candle_lighting_offset`. `CandleLightingModeMigration` runs while no mode is stored: missing or 18.0 -> LOCAL_CUSTOM, else OWN (value kept). Its only touch on PreferencesRepository is the `produceMigrations` list (expect a one-line conflict with TASK-126's migration there) plus read/save. `saveCandleLightingSetting` replaces `saveCandleLightingOffset`.
- Engine: `getShabbatInfo` / `getCandleLightingInstant` take the setting; before-sunset time = later of (sea-level sunset - minutes) and plag hamincha (GRA, the Zmanim screen's). The clamp applies to any setting (in practice only an own number or a very short polar-edge day triggers it). `getZmanim` needed no change (TASK-125.4 removed candle lighting from it).
- Call sites: DayDetailViewModel, CalendarViewModel.withEveningTimes, AgendaRepository, TodayWidgetSnapshot, WidgetSettings, ReminderAlarmPlan, AlarmSettings (rebuild trigger). ZmanimViewModel unaffected.
- Interim settings UI until TASK-125.3: the old slider stays; it shows the own number, else 18, and saving 18 stores LocalCustom (the migration's rule), anything else Own. SettingsState also carries `candleLighting` for 125.3.
- dayinfo: `--set candleLighting=local|N`, `--offset N` = own N; header shows the setting and the minutes at the city; each day with candles prints `Candle lighting basis: …`.
- GeoNames: new `scripts/geonames/coordinate_overrides.tsv` (applied before the merge, step 5) moves Ir Gannim 294649 to 31.75406, 35.17114 and Qiryat HaTekhniyyon 293839 to 32.77750, 35.02167 (Wikipedia coordinates). Rebuilt asset: exactly those two rows of places.txt change, no merge/alias change. Every unpopulated place in Jerusalem's district outside the boundary checked; Ir Gannim was the only misplaced one. Python tests (test_build_city_data, 2 new) and a Kotlin test (both now resolve to Jerusalem 40 / Haifa 30).
- Specs: PROJECT_SPEC line 17; README dayinfo; scripts/geonames/README.

## Verification (tested commit 407d164e on task-125.2-candle-setting)
- Full gate `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug`: BUILD SUCCESSFUL (/tmp/TASK-125.2/gate.log). `python3 -I scripts/geonames/test_build_city_data.py`: OK.
- New tests: CandleLightingModeMigrationTest (unset/18 -> LocalCustom, others Own kept, runs once, round trip), CandleLightingEngineTest (Jerusalem 2026-12-25 16:01 basis BeforeSunset(40); Jerusalem 40 / Haifa 30 / Tel Aviv 20 / Beersheba 20 / New York 18; custom follows place not Israel mode; own number everywhere; London own 60 on 2026-12-18 = plag, AtPlag, instant agrees; never before plag all 2026 Fridays; Shabbat -> RH AfterNightfall), DayInfoReportTest updated and new plag case. Notification/alarm tests updated to the setting (VerifyReschedulingEndToEndTest uses an own 18: see handover draft 1).
- dayinfo text (/tmp/TASK-125.2/dayinfo-text.txt, batch /tmp/TASK-125.2/batch-text.txt): Jerusalem 2026-12-25 card 16:01, reminder 08:00 "Candle lighting at 16:01 · Shabbat ends 17:21", hours-before 14:01; Today widget at Jerusalem (--city "Tel Aviv" --device-city Jerusalem) 16:01 while the screens show Tel Aviv 16:22; Tel Aviv 16:22 (20), Haifa 16:09 (30), New York 16:16 (18); Jerusalem --diaspora still 16:01; Jerusalem own 22 16:19; London 2026-12-18 own 60: 15:03:13 = Plag 15:03:13, basis at plag (sunset 15:52:12), London default 15:34 (18); Jerusalem 2026-09-12 after nightfall.
- Renders (/tmp/TASK-125.2/render/): b01 Jerusalem en day sheet, month chip (Fri 25: 16:01), agenda 16:01; b02 Jerusalem he; b03 Tel Aviv; b04 London own 60 (agenda 15:03).
- Roborazzi: 56 baselines re-recorded, all Jerusalem Friday candle-lighting changes (e.g. 4:19 PM -> 3:57 PM, 4:27 -> 4:05); list /tmp/TASK-125.2/roborazzi-rerecorded.txt, verify diffs /tmp/TASK-125.2/roborazzi-compare/. Verify failed 34; the other 22 are later captures in the same test methods (see handover draft 3).
- Limitations: no emulator run (none needed: no widget/alarm timing change beyond the computed instant, which the plan tests cover). Rounding untouched (TASK-124).

Store listing: Jerusalem Friday candle-lighting time changes (about 22 minutes earlier) on the Shabbat card, month chips and agenda in the store screenshots and walkthrough.

CI run 50884515156 passed on master (2f9013a50ce732a77ff1ffad21f38fcedc08839c).
<!-- SECTION:NOTES:END -->
