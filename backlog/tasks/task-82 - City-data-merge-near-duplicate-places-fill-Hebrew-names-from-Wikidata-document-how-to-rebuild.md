---
id: TASK-82
title: >-
  City data: merge near-duplicate places, fill Hebrew names from Wikidata,
  document how to rebuild
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T14:55:38Z'
updated_date: '2026-12-16T14:58:42Z'
labels:
  - city-picker
  - data
  - docs
dependencies: []
ordinal: 113000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request 2026-12-16, follow-up to TASK-81. GeoNames stays the only place list and coverage stays as it is (population 5,000+ outside Israel, all of Israel); raising the floor would drop communities such as New Square, Cedarhurst, Highland Park NJ, Beachwood OH, Edgware and Caulfield. The remaining problem is near-duplicate entries: same name, same region, a few km apart (e.g. the Pennsylvania Springfields 4561407/7259029, 1.4 km; Israeli settlements entered twice such as Talmon, Dolev, Oranit, Har Adar). In the 2026-12-16 download 28 same-name groups are all within 5 km; sunset differs by seconds. A few far-apart groups look wrong (Tse'elim 293106 vs 8469559 near Eilat, 187 km; Stone, Kent 61 km). Coordinator analysis: /Users/daniel/.paseo/evidence/task-82/dist.py and thr.py (run as python3 -I <script> <scripts/geonames> <download dir>); agent analysis: /Users/daniel/.paseo/evidence/task-81/.

Scope:
1. Data script step: when places share a display name (English) and region and lie within about 5 km, keep the more populous one (tie: lower id). Saved cities and old selections whose id was dropped must still resolve to the kept place (an id alias map shipped with the asset, or a documented equivalent).
2. Hand fixes for the far-apart oddities found by the analysis, in a small checked-in override file with a reason per line (drop, rename, or keep).
3. Hebrew names from Wikidata where GeoNames has none: match by the GeoNames id Wikidata stores (P1566), take the Hebrew label. Wikidata is CC0. The query result is committed as a pinned snapshot file in scripts/geonames so builds stay reproducible; refreshing it is a separate, documented step. GeoNames Hebrew and the existing hebrew overrides keep priority.
4. Documentation: scripts/geonames/README.md becomes the complete guide to recreating the city data from scratch: prerequisites, downloads and pinned hashes, every input and override file and what it is for, each pipeline step in order (selection, Israel/Judea and Samaria/Jerusalem handling, TASK-80 name folding, TASK-81 counties, dedup, Wikidata Hebrew), outputs and their formats, how to refresh GeoNames or Wikidata, how to run the tests, how to check the result (size, sample searches) and licences/attribution.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Same-name places in one region within about 5 km are merged into one entry in the asset; the Pennsylvania Springfields and the duplicated Israeli settlements appear once; ids of dropped places still resolve to the kept place for saved cities
- [ ] #2 Far-apart oddities found by the analysis are handled through a checked-in override file with a reason per entry
- [ ] #3 Places without a GeoNames Hebrew name get Wikidata's Hebrew label via a committed, pinned snapshot; GeoNames names and existing overrides take precedence; how many names were added is recorded
- [ ] #4 scripts/geonames/README.md lets someone recreate the asset from scratch and refresh GeoNames or Wikidata, covering every input, step, output, test and licence
- [ ] #5 Generator and Kotlin tests cover the merge, the id aliases and the Wikidata fallback; the asset rebuilds byte-identically from the committed inputs; asset and APK size change recorded
<!-- AC:END -->
