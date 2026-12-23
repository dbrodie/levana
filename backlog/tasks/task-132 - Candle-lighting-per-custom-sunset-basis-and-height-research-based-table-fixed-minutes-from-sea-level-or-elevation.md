---
id: TASK-132
title: >-
  Candle lighting: per-custom sunset basis and height, research-based table,
  fixed minutes from sea level or elevation
status: Done
assignee:
  - '@claude'
created_date: '2026-12-22T14:35:42Z'
updated_date: '2026-12-23T07:11:59Z'
field_updated_at:
  status: '2026-12-22T16:47:16.865Z'
  content: '2026-12-23T07:11:59.390Z'
labels:
  - candle-lighting
  - halacha
  - zmanim
  - store-listing
dependencies: []
priority: high
ordinal: 149000
workflow_history:
  - at: '2026-12-22T16:36:10Z'
    checked: {ac: [1, 2, 3, 4, 5]}
  - at: '2026-12-22T16:47:16Z'
    from: In Progress
    status: Done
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
- [x] #1 Each candle-lighting custom has minutes, a sunset basis and a height; the table above is implemented with matching by municipal boundary
- [x] #2 Jerusalem counts 40 from the elevation sunset at 786 m; Tel Aviv and the Bnei Brak group are 22 at sea level; Haifa 30 at sea level; new 30 and 40 rows added
- [x] #3 A fixed number of minutes can count from sea level or elevation; elevation uses the custom table's height or the bundled GeoNames height, never GPS altitude; existing users keep sea level
- [x] #4 Settings shows each custom's minutes and sunset basis; the Shabbat card's basis line is unchanged; dayinfo prints basis and height
- [x] #5 Every row of the Ministry dataset for Jerusalem (from 5786), Haifa, Tel Aviv and Be'er Sheva is matched, with the app at most one minute earlier and never later; fixture licence recorded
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
Store listing: Jerusalem candle lighting moves about 5 minutes later (agenda 3:57 → 4:02 PM on 20 Nov 2026). Store shots 1–5 change because of this task, 6–8 do not (rendered from master and from the branch and compared pixel by pixel). The committed store shots were already out of date on master (icons, havdalah chips). Renders: /tmp/TASK-132/store/<shot>.{before,master,after}.png; fastlane/ restored, nothing committed there.

## What changed
- **Table** (`domain/candle/CandleLightingCustoms.kt`): `CandleLightingCustom(minutes, basis, height)` with `SunsetBasis { SEA_LEVEL, ELEVATION }`, in the task's order. Heights are the GeoNames DEM at each place's point: Jerusalem 786, Beitar Illit 675, Beit El 866, Emanuel 404, Meron 653, Tel Zion 752 (Kokhav Ya'akov's; GeoNames has no Tel Zion). The Krayot are one custom over four municipalities (Kiryat Ata, Bialik, Motzkin, Yam). Ma'alot is the Ma'alot-Tarshiha municipality. Anything not listed stays ISRAEL 20 / DIASPORA 18.
- **Rule** (`CandleLightingRule.kt`, renamed from CandleLightingMinutes.kt): `ruleAt(location)` resolves minutes, basis and height. `Own(minutes, basis)` from elevation takes the custom's height, else `Location.placeHeight` (bundled GeoNames DEM), else sea level. GPS altitude (`Location.elevation`) is never read.
- **Engine** (`ZmanimRepository`): only the candle-lighting sunset is computed at the rule's height (a second calendar at that elevation). Shkia, plag (the clamp) and every other zman stay sea level, as before.
- **Preferences**: new key `candle_lighting_own_basis`; missing means sea level, so existing fixed-minutes users keep sea level with no write. `CityHeightMigration` (once) fills `placeHeight` into saved cities from the bundled data.
- **City data**: `build_city_data.py` writes the GeoNames DEM (≥ 0; -9999 → none) as a 10th `places.txt` column (format `levana-places-2`) and a `zones.tsv` column; assets rebuilt from the pinned 2026-12-16 download. Beitar Illit's point moved (coordinate_overrides.tsv, from Hebrew Wikipedia) out of a hole in its boundary; moved places keep their height.
- **Boundaries**: 20 new OSM elements through `build_candle_boundaries.py` (17 admin_level=8 relations; Modiin Illit `place=city` way 220261637, Meron relation 21217586 and Tel Zion way 94532257 as place areas, since OSM has no municipality for them); downloaded 2026-12-22, pins re-hashed. The 7 TASK-125 cities are byte-identical. 12,679 OSM vertices → 2,262. Report: /tmp/TASK-132/osm/build_report.txt, sweep of bundled places: /tmp/TASK-132/osm/sweep.txt.
- **APK size**: unsigned release APK 7,428,653 → 7,582,721 bytes (+154 KB: places.txt +105 KB compressed, code +33 KB, resources +15 KB); debug APK 75,613,406 → 76,887,812. Recorded in scripts/geonames/README.md.
- **Settings**: the row summary is "Local custom: Jerusalem 40 min (at the city’s height), Haifa 30, Tel Aviv 22, Israel 20, elsewhere 18". The dialog lists the customs grouped by minutes and sunset under "Follow local custom", and the fixed-minutes choice gains "From sunset at sea level / at the city’s height" with a note that the height never comes from GPS. The content scrolls. The Shabbat card's basis line is unchanged.
- **dayinfo**: `--offset N:elevation`; the header and each day print the rule ("custom JERUSALEM: 40 min before the sunset at 786 m (elevation)") and the sunset counted from next to Shkia. `--city` now carries the bundled height (`--location … NAME|COUNTRY|HEIGHT`). README "Day info" updated.
- **Licence / notices**: THIRD_PARTY_NOTICES.md (and its generator) gain the Ministry dataset (test data only), the GeoNames heights and moved places, and the new OSM places.

## Strings for owner review (EN / HE)
- Summary: "Local custom: Jerusalem %1$d min (at the city’s height), Haifa %2$d, Tel Aviv %3$d, Israel %4$d, elsewhere %5$d" / "מנהג המקום: ירושלים %1$d דק׳ (לפי גובה העיר), חיפה %2$d, תל אביב %3$d, ארץ ישראל %4$d, חוץ לארץ %5$d"
- Own from elevation: "Fixed: %1$d min before sunset at the city’s height, everywhere"
- Group line: "%1$d min (%2$s)" with "at the city’s height" / "at sea level"; "לפי גובה העיר" / "לפי גובה פני הים"
- Radios: "From sunset at sea level" / "From sunset at the city’s height"; "מהשקיעה לפי גובה פני הים" / "מהשקיעה לפי גובה העיר"
- Note: "The height comes from the city list, never from GPS. Where none is known, sea level." / "הגובה לפי רשימת הערים, לעולם לא לפי ה־GPS. כשאין גובה ידוע, לפי פני הים."
- Place names: "the Krayot" / "הקריות", "the rest of Israel" / "שאר ארץ ישראל", "the Diaspora" / "חוץ לארץ", "Ma’alot-Tarshiha", "Petah Tikva", etc. (candle_custom_*).

## Verification (tested commit 5ab993a5: the gate ran on its code; only this task file changed after)
- Gate + `:app:verifyRoborazziDebug --continue`: BUILD SUCCESSFUL; 1407 tests, 0 failures, 9 skipped; lint 0 errors, 59 warnings (one new: Typos "alot" on the place name Ma’alot-Tarshiha, like the existing "Alot hashachar"); checkScreenshotBaselines passed. Log /tmp/TASK-132/gate4.log.
- Python: test_build_city_data 40 OK, test_build_candle_boundaries 11 OK.
- Ministry fixture (`app/src/test/resources/candle/ministry_candle_lighting.tsv`, 427 rows, `MinistryCandleLightingTest`, summary /tmp/TASK-132/ministry_summary.txt):
  - Jerusalem from Rosh Hashana 5786, local custom: 77 rows; 73 app 1 min earlier, 2 exact, 2 after nightfall.
  - Tel Aviv from 5786: 77 rows; 41 exact, 34 one minute earlier, 2 after nightfall.
  - Haifa, all rows: 427; 221 exact, 204 one minute earlier, 2 after nightfall. Be'er Sheva, all rows: 427; 217 exact, 208 one minute earlier, 2 after nightfall.
  - Before 5786 the rows match Own(40) Jerusalem and Own(20) Tel Aviv at sea level (350 rows each, 0–1 min earlier).
  - Never later before sunset. The 2 after-nightfall rows per city are Rosh Hashana's second night from 5786 (2025-09-23, 2026-09-12): the Ministry now prints an after-nightfall time there, where until 5785 it printed a before-sunset one. The app already lights after nightfall (8.5°); rounded up it is the Ministry's minute or one later (Jerusalem 19:10:32 → 19:11), the after-nightfall rounding of TASK-124.
- dayinfo 2026-12-25 (`--seconds`; /tmp/TASK-132/dayinfo/evidence_out.txt, summary evidence_summary.txt):
  - Jerusalem 16:06:17 (40 before the 786 m sunset 16:46:17; Shkia 16:41:32 unchanged) — was 16:01.
  - Tel Aviv 16:20:31 (22, sea level); Bnei Brak 16:20:18 (22); Haifa 16:09:51 (30); Be'er Sheva 16:24:29 (ISRAEL 20).
  - New 30 town: Tiberias 16:07:46. New 40 town: Beitar Illit 16:06:31 (675 m; sunset 16:46:31, Shkia 16:42:07).
  - Fixed minutes from elevation: Safed `--offset 20:elevation` 16:22:17 (779 m), vs `--offset 20` 16:17:29; Shkia 16:37:29 both.
- Screenshots: 78 baselines re-recorded, each a pixel difference from the old one (checked by decoding both). Viewed: the agenda, six-row month and Settings compares (only candle times and the Settings summary change; sunset and the other zmanim do not) and every candle-lighting dialog image; the rest were not opened one by one. 2 added (`settings_dialog_candle_lighting_own_elevation_{en_light,he_dark}`). Settings renders EN/HE and all changed baselines: /tmp/TASK-132/renders/.

## Fixture licence
data.gov.il lists the dataset under licence "Other (Open)" (אחר (פתוח)) with no linked text; the site's terms pages did not load. Its FAQ (as quoted publicly) allows free use with attribution of the site, dataset and update date. Recorded in THIRD_PARTY_NOTICES.md with that attribution. Not confirmed from a licence text: owner to confirm.

CI run 51112558495 passed on master (8a291bb9a9315ea674eb156edf8f6776736fe8a2). Coordinator: Ministry dataset fixture committed with the data.gov.il attribution (owner may still ask to drop it).

Owner decisions (2026-12-23): keep the data.gov.il Ministry dataset as a test fixture (credited in THIRD_PARTY_NOTICES, tests only, not shipped). Keep the place mappings as they are: Ma'alot = the Ma'alot-Tarshiha municipality; the Krayot = Kiryat Ata, Bialik, Motzkin and Yam, at 30. Community candle-lighting customs abroad are not supported for now; Sephardi Jerusalem 20 is DRAFT-68.
<!-- SECTION:NOTES:END -->
