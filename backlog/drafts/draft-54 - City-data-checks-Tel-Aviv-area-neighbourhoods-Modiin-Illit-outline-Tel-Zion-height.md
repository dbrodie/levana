---
id: DRAFT-54
title: >-
  City data checks: Tel Aviv-area neighbourhoods, Modiin Illit outline, Tel Zion
  height
status: Draft
assignee: []
created_date: '2026-12-21T19:46:16Z'
updated_date: '2026-12-23T17:52:26Z'
labels:
  - geonames
  - candle-lighting
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Merged by the coordinator on the owner's instruction (2026-12-23) from DRAFT-54, DRAFT-65, DRAFT-66. Each part is kept in full below.

## Part from DRAFT-54: Check GeoNames neighbourhoods near Tel Aviv, Bnei Brak, Petach Tikva and Haifa for misplaced coordinates

TASK-125.2 fixed Ir Gannim (Jerusalem) and Qiryat HaTekhniyyon (Haifa) with `scripts/geonames/coordinate_overrides.tsv` and checked every unpopulated place in Jerusalem's district (the others outside the boundary really are outside: Ramat Rahel, Ma'oz Tsiyyon, Ora, Motsa Illit, Even Sappir). The other cities were not checked. `/tmp/TASK-125.1/scratch/classified.tsv` lists neighbourhoods 100–450 m outside a boundary, e.g. Neve On and Shkhunat HaShahar (Bnei Brak, 112 m), Shikun Illit and Qiryat Yosef (Tel Aviv, 114 m / 141 m), Neve Gan (Tel Aviv, 133 m), Qiryat Nahum (Haifa, 363 m). Each should be compared with Wikipedia / OSM; a misplaced one gets 20 instead of 40 or 30 (Tel Aviv and Bnei Brak are 20 either way today, so only Petach Tikva, Haifa, Safed and Zikhron Ya'akov change a time). Method: README "5. Coordinates"; script /tmp/TASK-125.2/scratch/jer_out.py (filter by district) with /tmp/TASK-125.1/scratch/classify.py.

## Part from DRAFT-65: Modiin Illit's candle-lighting area is OSM's place outline, not the municipality

Found in TASK-132. OpenStreetMap has no `admin_level=8` boundary for Modiin Illit, so its custom (30, sea level) is matched by the city's `place=city` way 220261637, OSM's outline of the built-up city. Bundled points near it that fall outside: Mattityahu (282804, PS STLMT, pop 0), "Menora" (pop 0), "Horon Gimmel" (pop 0) and Hashmonaim/Kfar HaOranim (separate communities). Whether the first three are Modiin Illit neighbourhoods was not checked. Sweep output: /tmp/TASK-132/osm/sweep.txt.

Proposal: check the three points against the municipality (Hebrew Wikipedia, the Ministry of Interior's layer when it can be downloaded) and add OSM's municipal boundary when one appears; fix any point with `coordinate_overrides.tsv` or `place_overrides.tsv`.

## Part from DRAFT-66: Tel Zion's candle-lighting height is Kokhav Ya'akov's GeoNames height

Found in TASK-132. GeoNames has no place for Tel Zion, the Haredi part of Kokhav Ya'akov. Its custom (40 from elevation) uses Kokhav Ya'akov's GeoNames height (283046, DEM 752 m), the settlement it belongs to; Tel Zion's own ground is within a few tens of metres of it (OSM way 94532257 centre 31.8796, 35.2384; Kokhav Ya'akov's point 31.881, 35.244, outside Tel Zion's area). No bundled place falls inside Tel Zion's area, so only a GPS fix or a saved Kokhav Ya'akov neighbourhood point gets it. If a luach or the community publishes a height, use it.
<!-- SECTION:DESCRIPTION:END -->
