---
id: DRAFT-56
title: >-
  Hebrew county names that are just the city name (e.g. "לוס אנגלס" for Los
  Angeles County)
status: Draft
assignee: []
created_date: '2026-12-16T14:55:23Z'
labels:
  - city-picker
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-81. In the Hebrew UI, a county's name is GeoNames' `he` name for the county, else the English one (36 of 596 bundled counties have a Hebrew name). Some Hebrew names drop the word for county: Brentwood, Los Angeles County reads "לוס אנגלס, קליפורניה, ארצות הברית" in Hebrew, which looks like a city. Others have it ("מחוז קוק", "מחוז נסאו"). Evidence: /Users/daniel/.paseo/evidence/task-81/03-he-brentwood.png; the list is in app/src/main/assets/geonames/counties.tsv (third column). Proposal: a small county override table in scripts/geonames (like region_overrides.tsv), or prefix "מחוז" when the Hebrew county name equals the Hebrew name of the county's main city. Low priority.
<!-- SECTION:DESCRIPTION:END -->
