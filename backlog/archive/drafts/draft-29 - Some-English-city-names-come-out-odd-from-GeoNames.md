---
id: DRAFT-29
title: Some English city names come out odd from GeoNames
status: Draft
assignee: []
created_date: '2026-12-16T12:14:58Z'
labels:
  - city-picker
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
GeoNames' English names are sometimes not what users expect: Puyang is shown as "Pujiang"; "City of Taguig" instead of Taguig; Israeli places use romanization marks, e.g. "Kfar H̱abad", "Mevo H̱amma" (H with macron below). Search still finds them (the normalizer folds the mark), but the display looks wrong. Found in TASK-57.17 while checking results.

Proposal: in `scripts/geonames/build_city_data.py`, fold the macron below (U+0331) in English display names, and add the few clear cases to `english_overrides.tsv` (added in TASK-57.17 for clearly wrong names such as Beitar Illit's).
<!-- SECTION:DESCRIPTION:END -->
