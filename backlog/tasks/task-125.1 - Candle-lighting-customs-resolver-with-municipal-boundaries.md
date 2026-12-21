---
id: TASK-125.1
title: Candle-lighting customs resolver with municipal boundaries
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T13:41:49Z'
updated_date: '2026-12-21T19:26:26Z'
labels:
  - zmanim
  - candle-lighting
dependencies: []
parent_task_id: TASK-125
priority: high
ordinal: 139000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Part of TASK-125 (read the parent for the table and the design).

New pure `domain/candle/CandleLightingCustoms.kt`: `minutesFor(location)` returns the minutes and a label key (JERUSALEM, PETACH_TIKVA, HAIFA, ZIKHRON_YAAKOV, SAFED, TEL_AVIV, BNEI_BRAK, ISRAEL, DIASPORA).

**Matching**
- Point-in-polygon on latitude and longitude, using small simplified municipal polygons (about 30–60 vertices each) for each custom city. One mechanism then covers bundled cities, Jerusalem neighbourhoods (Ramot, Gilo and the `jerusalem.tsv` places), GPS fixes and older saved cities without a GeoNames ID.
- A GeoNames ID alone is not enough, and a radius cannot tell Ramot from Mevaseret Zion.
- **Polygon source:** Israel CBS or data.gov.il municipal boundaries, or OSM. OSM is ODbL and needs an attribution line in `generate_third_party_notices.py`. Record the source and licence, and keep any preparation script under `scripts/geonames/`.
- **Israel** means `countryCode == "IL"`, or for a fix with no country the Asia/Jerusalem zone, the rule `resolveIsInIsrael` uses today. Towns bordering Jerusalem (Mevaseret, Ma'ale Adumim, Giv'at Ze'ev, Beitar) get 20.
- Tel Aviv and Bnei Brak each have their own entry, even while their value equals the rest of Israel's, so either can be changed alone.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 minutesFor returns the table's value for each listed city, its neighbourhoods and GPS points inside it
- [x] #2 Points just outside Jerusalem (Mevaseret, Ma'ale Adumim) get 20; a fix with no country in the Asia/Jerusalem zone counts as Israel; places abroad get 18
- [x] #3 Tel Aviv and Bnei Brak are separate table entries
- [x] #4 Polygon data source and licence recorded; third-party notices updated if needed
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Boundaries: OpenStreetMap admin_level=8 municipal relations (all tagged source=Israel Ministry of Interior), fetched from the OSM API (relation/<id>/full): Jerusalem 1381350, Petah Tikva 1382816, Haifa 1387888, Zikhron Ya'akov 1392828, Safed 1379335, Tel Aviv-Yafo 1382494, Bnei Brak 1382817. data.gov.il boundary downloads are blocked to scripts (CloudFront 403), so OSM (ODbL) it is.
2. Prep script scripts/geonames/build_candle_boundaries.py (stdlib only): fetch or read the OSM XML, assemble outer/inner rings, Douglas-Peucker in metres to a fixed tolerance, check the simplified ring is simple and measure the error against the full boundary on a grid; write generated Kotlin domain/candle/CandleLightingBoundaries.kt (lat/lon arrays, relation ids and versions in comments). Test for the script beside it.
3. domain/candle/CandleLightingCustoms.kt: enum CandleLightingCustom(minutes) JERUSALEM 40, PETACH_TIKVA 40, HAIFA 30, ZIKHRON_YAAKOV 30, SAFED 30, TEL_AVIV 20, BNEI_BRAK 20, ISRAEL 20, DIASPORA 18; minutesFor(location) / customFor(location): Israel = countryCode IL, or no countryCode and the place's zone has Asia/Jerusalem's rules; inside Israel point-in-polygon (bbox first, even-odd with holes) for each city, else ISRAEL; outside Israel DIASPORA. Pure Kotlin, no Android.
4. Tests (JVM): every city's centre and named neighbourhoods/GPS points, jerusalem.tsv places via CityRepository table, Mevaseret, Ma'ale Adumim, Giv'at Ze'ev, Beitar, Ramat Gan/Givatayim beside TLV/Bnei Brak, a fix with no country in Asia/Jerusalem and in another zone, places abroad, separate TEL_AVIV/BNEI_BRAK entries.
5. Notices: ODbL attribution in generate_third_party_notices.py and THIRD_PARTY_NOTICES.md; README section in scripts/geonames. Gate incl. verifyRoborazziDebug.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Implementation
- `domain/candle/CandleLightingCustoms.kt`: `enum CandleLightingCustom(minutes)` (JERUSALEM 40, PETACH_TIKVA 40, HAIFA 30, ZIKHRON_YAAKOV 30, SAFED 30, TEL_AVIV 20, BNEI_BRAK 20, ISRAEL 20, DIASPORA 18; the constant is the label key) and `CandleLightingCustoms.minutesFor(location)`. A point inside a city's municipal boundary (bbox, then even-odd point-in-polygon with holes) gets that city's custom whatever its country code or zone. Otherwise ISRAEL when countryCode is IL, or with no country code when the zone has Asia/Jerusalem's rules (`resolveIsInIsrael(AUTO, zone)`, aliases Asia/Tel_Aviv and Israel included; a bad zone id is not Israel); else DIASPORA. Pure Kotlin, nothing wired in (TASK-125.2).
- Decision: the polygon is checked before the country. A fix inside Jerusalem from a phone still on New York time gets 40, since the custom follows the place. Rest-of-Israel still goes by country/zone, as the task says.
- `CandleLightingBoundaries.kt` is generated by `scripts/geonames/build_candle_boundaries.py` (stdlib; pins in `candle_boundaries.sha256`; tests in `test_build_candle_boundaries.py`; README section "Candle-lighting boundaries").

## Data source and licence
- OpenStreetMap admin_level=8 relations, all tagged source=Israel Ministry of Interior: Jerusalem 1381350 v103, Petah Tikva 1382816 v51, Haifa 1387888 v80, Zikhron Ya'akov 1392828 v24, Safed 1379335 v24, Tel Aviv-Yafo 1382494 v120, Bnei Brak 1382817 v48, downloaded 2026-12-21 from the OSM API (relation/<id>/full). ODbL 1.0, (c) OpenStreetMap contributors. Attribution added to generate_third_party_notices.py and THIRD_PARTY_NOTICES.md (regenerated by the script: byte-identical to the edit).
- data.gov.il (Ministry of Interior / CBS layers) was tried first. Its downloads return a CloudFront 403 to scripted clients, so it was not used. Every city has an authoritative boundary (OSM's copy of the Ministry's); no approximation was needed.
- Simplification: Douglas-Peucker in metres at 40 m tolerance, keeping only OSM vertices, with a simplicity check (no ring needed the fallback). Result: 6,138 vertices to 916 (Jerusalem 263 with 2 outer rings and 2 holes, Zikhron 167, Petah Tikva 144, Haifa 115, Tel Aviv 109, Safed 94, Bnei Brak 24); about 23 KB of source. On a 25 m grid, the farthest point where the simplified and full boundaries disagree is 31–36 m from the OSM line. This is more than the 30–60 vertices the task suggested: at that size Jerusalem's boundary would be off by hundreds of metres near Ramot/Mevaseret, and the data stays small.
- Jerusalem's holes are Ramat Rachel kibbutz and land by Beit Zayit (both Mateh Yehuda), so those get 20.

## Verification (tested on the commit with these notes)
- `CandleLightingCustomsTest` (10 tests, JVM, reads the real places.txt/aliases.tsv and scripts/geonames/jerusalem.tsv): the table; TLV/Bnei Brak separate, with Ramat Gan/Giv'atayim at ISRAEL; bundled city centres; all 8 jerusalem.tsv places plus Old City, Pisgat Ze'ev, Talpiot, Ramot Eshkol, Kiryat Moshe, Kfar Sha'ul and Motza resolve to JERUSALEM; Mevaseret, Ma'ale Adumim, Giv'at Ze'ev, Beitar Illit, Motza Illit, Beit Zayit, Ora, Har Gilo and Ramat Rachel resolve to ISRAEL; GPS points (Kotel, Ramot, Gilo, Neve Ya'akov, Har Homa, Hadassah Ein Kerem, the Technion, Azrieli, Jaffa, R. Akiva St, etc.); a fix with no country by zone; a legacy saved city with no id; places abroad and Bethlehem (PS) at 18. A sweep checks that every bundled IL place is non-DIASPORA and no non-IL place matches a city.
- Offline check (/tmp/TASK-125.1/scratch): all 1,928 bundled Israel-zone places land on the same side of every boundary in the full and simplified polygons (0 differ).
- Script: `python3 -I scripts/geonames/test_build_candle_boundaries.py` passes 9/9; a rebuild from the pinned download is byte-identical.
- Full gate `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug`: BUILD SUCCESSFUL; 1,311 tests, 0 failures, 9 skipped; no lint issues in the new files. Log: /tmp/TASK-125.1/gate.log.

## Open questions / limits
- Bundled coordinates are in thousandths of a degree (about 100 m), so a bundled place within about 100 m of a boundary can land on either side. GPS fixes are exact.
- GeoNames puts Ir Gannim (294649) about 2 km west of the neighbourhood, outside Jerusalem, and Qiryat HaTekhniyyon (293839) about 260 m outside Haifa. Both are in the handover as drafts.
- Places labelled PS (Bethlehem, Abu Dis) get 18, per the 'Israel means IL' rule (Hebcal does the same).
- Handover: backlog/handover/TASK-125.1.md (3 drafts: Ir Gannim, Technion point, OSM credit on the About screen).

CI run 50879016438 passed on master (b89a8ae00d7276cd5d2b7bdd48aeeef9e1a4c7f3).
<!-- SECTION:NOTES:END -->
