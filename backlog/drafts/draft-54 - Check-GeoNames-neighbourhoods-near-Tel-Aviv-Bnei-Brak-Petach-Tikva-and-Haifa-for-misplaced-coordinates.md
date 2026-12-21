---
id: DRAFT-54
title: >-
  Check GeoNames neighbourhoods near Tel Aviv, Bnei Brak, Petach Tikva and Haifa
  for misplaced coordinates
status: Draft
assignee: []
created_date: '2026-12-21T19:46:16Z'
labels:
  - geonames
  - candle-lighting
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TASK-125.2 fixed Ir Gannim (Jerusalem) and Qiryat HaTekhniyyon (Haifa) with `scripts/geonames/coordinate_overrides.tsv` and checked every unpopulated place in Jerusalem's district (the others outside the boundary really are outside: Ramat Rahel, Ma'oz Tsiyyon, Ora, Motsa Illit, Even Sappir). The other cities were not checked. `/tmp/TASK-125.1/scratch/classified.tsv` lists neighbourhoods 100–450 m outside a boundary, e.g. Neve On and Shkhunat HaShahar (Bnei Brak, 112 m), Shikun Illit and Qiryat Yosef (Tel Aviv, 114 m / 141 m), Neve Gan (Tel Aviv, 133 m), Qiryat Nahum (Haifa, 363 m). Each should be compared with Wikipedia / OSM; a misplaced one gets 20 instead of 40 or 30 (Tel Aviv and Bnei Brak are 20 either way today, so only Petach Tikva, Haifa, Safed and Zikhron Ya'akov change a time). Method: README "5. Coordinates"; script /tmp/TASK-125.2/scratch/jer_out.py (filter by district) with /tmp/TASK-125.1/scratch/classify.py.
<!-- SECTION:DESCRIPTION:END -->
