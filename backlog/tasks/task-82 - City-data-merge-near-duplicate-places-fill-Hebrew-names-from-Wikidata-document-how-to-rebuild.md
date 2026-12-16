---
id: TASK-82
title: >-
  City data: merge near-duplicate places, fill Hebrew names from Wikidata,
  document how to rebuild
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T14:55:38Z'
updated_date: '2026-12-16T15:01:44Z'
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

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Generator: after names load, merge places with the same English display name, country and admin1 within 6 km ('about 5 km': the 31 groups under 6 km are all one place; the next is 9 km, two different Holon neighbourhoods). Greedy by (-population, id): each place joins the first kept place within range. Kept place keeps its own names/population; merged places add their search keys and supply a Hebrew name only if the kept one has none. New asset aliases.tsv (dropped id, kept id).
2. New scripts/geonames/place_overrides.tsv (id, merge <id> | drop | keep, reason): Tse'elim 8469559 (Eilat neighbourhood) merged into Eilat; copied-population ghosts dropped (Stone 2636826 Kent, Red Hill SC 4592485, Vincent CA 5406421); 'keep' exempts a place from the automatic merge. English renames for distinct same-named communities (Ben Shemen youth village, Moshav Merhavya) go in english_overrides.tsv.
3. Wikidata Hebrew: fetch_wikidata_hebrew.py queries WDQS in batches for bundled ids lacking a Hebrew name (P1566 -> he label), writes wikidata_hebrew.tsv (geonames id, QID, label; sorted; pinned). Build uses it after GeoNames/overrides, rejecting non-Hebrew-script labels and labels with disambiguation (parentheses, commas). Count recorded.
4. App: CityRepository loads aliases.tsv; localize() resolves a dropped id to the kept id (Hebrew name, saved-check in picker). Kotlin tests for alias + Wikidata name.
5. README rewritten as the full rebuild guide; Python tests + fixture rows for merge, overrides, Wikidata; rebuild twice, byte-identical; record asset/APK sizes; gate + emulator check.
<!-- SECTION:PLAN:END -->
