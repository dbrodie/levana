---
id: DRAFT-40
title: >-
  Puyang search lists a Zhejiang town first because GeoNames gives it Puyang
  City's population
status: Draft
assignee: []
created_date: '2026-12-16T13:06:38Z'
labels:
  - city-picker
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-80, while checking the "Pujiang for Puyang" name that TASK-57.17 reported. The name is not wrong. GeoNames 1798425 "Puyang" (浦阳) is the subdistrict that is the seat of Pujiang County, Zhejiang (29.457 N, 119.889 E). Its preferred English name, "Pujiang", is the county's name. What is wrong is its population: 3,590,000, which is the figure for Puyang City, Henan. The Henan city is 9181182 "Puyang" (35.756 N, 115.044 E, 655,674 people). So a search for "Puyang" lists "Pujiang, Zhejiang" first and Puyang, Henan second.

Evidence: the pinned download (sources.sha256, 2026-12-16), cities5000 rows 1798425 and 9181182.

Proposal: decide whether the data script should fix clearly wrong GeoNames populations. One option is a small `population_overrides.tsv` keyed by GeoNames id, like the name overrides. The other is to leave GeoNames' figures as they are. Either way, the display name stays "Pujiang".
<!-- SECTION:DESCRIPTION:END -->
