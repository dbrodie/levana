---
id: DRAFT-60
title: Neve Yaakov's GeoNames point is 4 km from the neighbourhood
status: Draft
assignee: []
created_date: '2026-12-16T16:31:32Z'
labels:
  - city-picker
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-84 (Part A check). GeoNames 294047 "Newe Yaacov" (Hebrew נווה יעקב, from Wikidata) sits at 31.800, 35.233, next to Ammunition Hill (Hebrew Wikipedia geosearch: אמונה (פסל) 17 m, גבעת התחמושת), about 4 km south of Neve Yaakov (~31.84, 35.24). The name is right; the coordinates are GeoNames' rounded 1/60° values. Zmanim move by well under a minute, so it is minor, but a user picking Neve Yaakov gets a point in another neighbourhood. Other Jerusalem/Israeli PPLX entries with 1/60°-rounded coordinates may be similarly off (Qiryat Ono 293977 was 4.5 km off; merged in TASK-84). Evidence: /Users/daniel/.paseo/evidence/task-84/work/hewiki_geosearch.txt. Proposal: a small coordinate-override column/table in scripts/geonames (source per line), or leave it.
<!-- SECTION:DESCRIPTION:END -->
