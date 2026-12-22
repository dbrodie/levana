---
id: DRAFT-64
title: >-
  A fixed number of candle-lighting minutes from elevation counts a GPS location
  from sea level
status: Draft
assignee: []
created_date: '2026-12-22T16:37:46Z'
labels:
  - candle-lighting
  - zmanim
  - location
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-132. "A fixed number of minutes" counted "from sunset at the city's height" uses the place's custom's height (Jerusalem 786 m and the other 40-minute elevation towns) or else the bundled GeoNames height saved with a city (`Location.placeHeight`). A current-location GPS fix has neither outside those towns, and GPS altitude is never used (it varies and can be negative, DRAFT-47), so such a user counts from sea level. The Settings dialog says so ("Where none is known, sea level"), and `scripts/dayinfo` prints "elevation chosen, but no height is known here".

Proposal, for the owner to decide: give a fix the height of the nearest bundled place within a few kilometres (the table is already loaded for search; the lookup could run when the fix is stored, in `LocationService.refresh`), or keep sea level. Evidence: `CandleLightingEngineTest.anOwnNumberFromElevationNeverUsesGpsAltitude`.
<!-- SECTION:DESCRIPTION:END -->
