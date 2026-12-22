---
id: TASK-132
title: >-
  Candle lighting: per-custom sunset basis and height, research-based table,
  fixed minutes from sea level or elevation
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-22T14:35:42Z'
updated_date: '2026-12-22T15:36:37Z'
labels:
  - candle-lighting
  - halacha
  - zmanim
  - store-listing
dependencies: []
priority: high
ordinal: 149000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decision (2026-12-22), after the candle-lighting research (/tmp/candle-israel/REPORT.md, sections 1, 1A, 2; sources under /tmp/candle-israel/sources/, listed in FETCHED.txt). Follows TASK-125 (local custom or a fixed number of minutes, plag clamp).

## Rule
Each city follows what its own rabbinate chose: the minutes **and** whether they are counted from sea-level sunset or from sunset with elevation (and which height). The official source the Jerusalem and Haifa religious councils link to is the Ministry of Religious Services app (gov.il/apps/dat/shabattimes), which reads the data.gov.il dataset 'candle-lighting times for Shabbat and festivals' (427 rows, 2019 to 2027-01-02; Jerusalem, Haifa, Tel Aviv, Be'er Sheva). Its method was fitted from the rows (report 1A).

## Table: each custom gets minutes, sunset basis and height
| Custom | Minutes | Sunset | Evidence |
|---|---|---|---|
| Jerusalem (municipality) | 40 | **elevation, 786 m** (GeoNames DEM at Jerusalem's point; the Ministry rows since Rosh Hashana 5786 fit 786 to 800 m, 74 of 75 rows) | Ministry dataset, high |
| Beitar Illit, Emanuel, Tel Zion, Beit El, Meron | 40 | elevation (each place's own height) | luachs (Itim, Chazon Shamayim), medium |
| Petach Tikva | 40 | sea level | Itim definition '40 from sea level', high for 40 |
| Haifa | 30 | **sea level** | Ministry dataset, high |
| Safed | 30 | sea level **for now** (its rabbinate's basis is unknown; luachs use elevation) | medium |
| Zikhron Ya'akov, Tiberias, the Krayot, Nahariya, Karmiel, Ma'alot, Modiin Illit, Kiryat Ye'arim, Netivot, Ofakim | 30 | sea level unless the report gives a rabbinate basis | luachs, medium |
| Tel Aviv | **22** | sea level | Ministry dataset (22 since Sept 2025), high |
| Bnei Brak, Ramat Gan, Givatayim, Ashdod | **22** | sea level | Bnei Brak publication, Chazon Shamayim, Itim; medium to high |
| Rest of Israel (default) | 20 | sea level | most sources; Ministry Be'er Sheva row |
| Outside Israel | 18 | sea level | unchanged |

Places not in the list stay on the default (Beit Shemesh, Ma'ale Adumim, Giv'at Ze'ev, Hebron, Kiryat Arba, Rehovot and Elad are unresolved; report section 5). Edge cases like Efrat (20 from Jerusalem's sunset) are out of scope. Matching keeps TASK-125's approach (municipal boundaries, OSM ODbL); new places need boundaries added through scripts/geonames/build_candle_boundaries.py.

## A fixed number of minutes
The user also chooses the sunset: sea level (default) or elevation. Elevation uses a height for the place: the custom table's height where the place has one, otherwise the GeoNames height bundled with the city data (add GeoNames' elevation/DEM column to the asset; scripts/geonames/README.md section 5 currently drops it on purpose, update it). GPS altitude is never used (it varies and can be negative, DRAFT-47). Migration: existing fixed-minutes users keep sea level.

## Display
- The Settings table/summary and the dialog show each custom's minutes **and** its sunset basis (e.g. 'ירושלים 40 דק׳ (לפי גובה העיר)'). The Shabbat card's basis line stays as it is (owner: the table shows it, not each card).
- The fixed-minutes choice shows the sea level / elevation option.
- dayinfo prints the basis and height.

## Tests
- Save the data.gov.il dataset (check and record its licence first) as a test fixture and check every row for the four cities. Jerusalem from Rosh Hashana 5786 on with the elevation basis. The Ministry's times fit only when rounded up, while the app rounds candle lighting down (TASK-124), so allow the app to be up to one minute earlier, never later.
- Jerusalem 2026-12-25: 16:06/16:07 (luachs and Ministry), not 16:01.
- Unit tests for each table row's basis, the fixed-minutes elevation option, the migration and the plag clamp still applying.

## Store listing
The walkthrough and Shabbat cards show candle-lighting times; check whether store screenshots change (Jerusalem time moves by about 5 minutes).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Each candle-lighting custom has minutes, a sunset basis and a height; the table above is implemented with matching by municipal boundary
- [ ] #2 Jerusalem counts 40 from the elevation sunset at 786 m; Tel Aviv and the Bnei Brak group are 22 at sea level; Haifa 30 at sea level; new 30 and 40 rows added
- [ ] #3 A fixed number of minutes can count from sea level or elevation; elevation uses the custom table's height or the bundled GeoNames height, never GPS altitude; existing users keep sea level
- [ ] #4 Settings shows each custom's minutes and sunset basis; the Shabbat card's basis line is unchanged; dayinfo prints basis and height
- [ ] #5 Every row of the Ministry dataset for Jerusalem (from 5786), Haifa, Tel Aviv and Be'er Sheva is matched, with the app at most one minute earlier and never later; fixture licence recorded
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. **Domain** (`domain/candle/`): `SunsetBasis { SEA_LEVEL, ELEVATION }`. `CandleLightingCustom(minutes, basis, height)`; heights are the GeoNames DEM at the bundled place's point (as Jerusalem's 786): Jerusalem 281184 → 786, Beitar Illit 284375 → 675, Emanuel 283610 → 404, Beit El 12156437 → 866, Meron 294258 → 653, Tel Zion (no GeoNames place; Kokhav Ya'akov 283046, the settlement it is part of) → 752. New rows per the table: 40 elevation (Beitar Illit, Emanuel, Tel Zion, Beit El, Meron); 30 sea level (Tiberias, Kiryat Ata, Kiryat Bialik, Kiryat Motzkin, Kiryat Yam, Nahariya, Karmiel, Ma'alot-Tarshiha, Modiin Illit, Kiryat Ye'arim, Netivot, Ofakim); 22 sea level (Tel Aviv, Bnei Brak, Ramat Gan, Givatayim, Ashdod); Safed 30 sea level; Petach Tikva 40 sea level; Haifa 30 sea level; Israel 20 / Diaspora 18 sea level. A resolved `CandleLightingRule(minutes, basis, height)` replaces `minutesAt`.
2. **Fixed minutes**: `CandleLightingSetting.Own(minutes, basis = SEA_LEVEL)`. Elevation height = the place's custom height if its custom has one, else the place's bundled GeoNames height (`Location.placeHeight`); no known height (a GPS fix outside those cities) counts from sea level and says so. GPS altitude (`Location.elevation`) is never read. Stored under a new key; a missing key is sea level, so existing users keep sea level with no write.
3. **Engine** (`ZmanimRepository.candleLighting`): only the candle-lighting sunset uses the rule's height (KosherJava `sunset` on a calendar at that height); every other zman, plag (the clamp) and Shkia stay sea level.
4. **City data**: `build_city_data.py` writes the GeoNames DEM (≥ 0; no-data → empty) as a new `places.txt` column and a `zones.tsv` column; README section 5 updated; asset rebuilt from the pinned 2026-12-16 download. `CityTable`/`CityRepository` read it into `Location.placeHeight`. Saved cities from before get theirs once through a DataStore migration (by GeoNames id, aliases and legacy names).
5. **Boundaries**: `build_candle_boundaries.py` gains the new OSM relations (admin_level 8 municipalities) and, where OSM has no municipality (Modiin Illit; Meron and Tel Zion, which are in regional councils), the place's own OSM area (way or multipolygon); fetched, pinned, regenerated, README updated. APK size before/after recorded.
6. **Display**: Settings row summary and the dialog show each custom's minutes and basis (grouped table under the local-custom choice); the fixed-minutes choice gets a sea level / elevation choice. The Shabbat card basis line is unchanged. dayinfo prints the custom, minutes, basis and height.
7. **Tests**: the data.gov.il dataset as a test fixture (licence checked and recorded first) checked row by row for Jerusalem from Rosh Hashana 5786, Tel Aviv from 5786, Haifa and Be'er Sheva (all rows), the app 0–1 minute earlier, never later; Jerusalem 2026-12-25 16:06; unit tests per table row, fixed-minutes elevation, migration (basis default and city heights), plag clamp with elevation; customs test updated; `test_build_*` updated.
8. **Verify**: AGENTS.md gate + `:app:verifyRoborazziDebug`; re-record only failing baselines; dayinfo evidence (Jerusalem, Tel Aviv, Bnei Brak, Haifa, Be'er Sheva, a new 30 and a new 40 town, fixed-minutes elevation) and Settings renders EN/HE in /tmp/TASK-132/. Discoveries to backlog/handover/TASK-132.md.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Store listing: Jerusalem candle lighting moves about 5 minutes later; check walkthrough/store screenshots at release.
<!-- SECTION:NOTES:END -->
