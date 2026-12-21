---
id: TASK-125.1
title: Candle-lighting customs resolver with municipal boundaries
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T13:41:49Z'
updated_date: '2026-12-21T18:52:12Z'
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
- [ ] #1 minutesFor returns the table's value for each listed city, its neighbourhoods and GPS points inside it
- [ ] #2 Points just outside Jerusalem (Mevaseret, Ma'ale Adumim) get 20; a fix with no country in the Asia/Jerusalem zone counts as Israel; places abroad get 18
- [ ] #3 Tel Aviv and Bnei Brak are separate table entries
- [ ] #4 Polygon data source and licence recorded; third-party notices updated if needed
<!-- AC:END -->
