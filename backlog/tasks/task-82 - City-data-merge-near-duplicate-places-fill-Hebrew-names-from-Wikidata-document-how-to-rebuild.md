---
id: TASK-82
title: >-
  City data: merge near-duplicate places, fill Hebrew names from Wikidata,
  document how to rebuild
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T14:55:38Z'
updated_date: '2026-12-16T15:46:56Z'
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
- [x] #1 Same-name places in one region within about 5 km are merged into one entry in the asset; the Pennsylvania Springfields and the duplicated Israeli settlements appear once; ids of dropped places still resolve to the kept place for saved cities
- [x] #2 Far-apart oddities found by the analysis are handled through a checked-in override file with a reason per entry
- [x] #3 Places without a GeoNames Hebrew name get Wikidata's Hebrew label via a committed, pinned snapshot; GeoNames names and existing overrides take precedence; how many names were added is recorded
- [x] #4 scripts/geonames/README.md lets someone recreate the asset from scratch and refresh GeoNames or Wikidata, covering every input, step, output, test and licence
- [x] #5 Generator and Kotlin tests cover the merge, the id aliases and the Wikidata fallback; the asset rebuilds byte-identically from the committed inputs; asset and APK size change recorded
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Generator: after names load, merge places with the same English display name, country and admin1 within 6 km ('about 5 km': the 31 groups under 6 km are all one place; the next is 9 km, two different Holon neighbourhoods). Greedy by (-population, id): each place joins the first kept place within range. Kept place keeps its own names/population; merged places add their search keys and supply a Hebrew name only if the kept one has none. New asset aliases.tsv (dropped id, kept id).
2. New scripts/geonames/place_overrides.tsv (id, merge <id> | drop | keep, reason): Tse'elim 8469559 (Eilat neighbourhood) merged into Eilat; copied-population ghosts dropped (Stone 2636826 Kent, Red Hill SC 4592485, Vincent CA 5406421); 'keep' exempts a place from the automatic merge. English renames for distinct same-named communities (Ben Shemen youth village, Moshav Merhavya) go in english_overrides.tsv.
3. Wikidata Hebrew: fetch_wikidata_hebrew.py queries WDQS in batches for bundled ids lacking a Hebrew name (P1566 -> he label), writes wikidata_hebrew.tsv (geonames id, QID, label; sorted; pinned). Build uses it after GeoNames/overrides, rejecting non-Hebrew-script labels and labels with disambiguation (parentheses, commas). Count recorded.
4. App: CityRepository loads aliases.tsv; localize() resolves a dropped id to the kept id (Hebrew name, saved-check in picker). Kotlin tests for alias + Wikidata name.
5. README rewritten as the full rebuild guide; Python tests + fixture rows for merge, overrides, Wikidata; rebuild twice, byte-identical; record asset/APK sizes; gate + emulator check.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
**Tested commit:** 11c4fee (branch task-82-city-data-dedup-wikidata; the commit after it only touches README/handover/task text). Evidence: /Users/daniel/.paseo/evidence/task-82/.

**What changed**
- Generator (scripts/geonames/build_city_data.py): merge_places() merges places with the same English name, country and admin1 within MERGE_KM = 6 km ('about 5 km': all 31 groups under 6 km in the 2026-12-16 download are one place entered twice, except two distinct-community pairs; the next group is 9 km). Most populous stays (tie: lower id); merged places' names stay search keys and supply a Hebrew name if the kept one has none. New asset aliases.tsv (dropped id -> kept id), 30 lines. App: CityRepository.localize() resolves ids through it, so a saved city keeps its Hebrew name and the picker marks the kept place saved (PreferencesRepository localizes on every read; nothing stored is migrated).
- place_overrides.tsv (id, merge/drop/keep, target, name, reason): Tse'elim 8469559 (an Eilat neighbourhood) merged into Eilat; ghost entries with a copied population dropped: Stone 2636826 (Kent), Red Hill 4592485 (SC), Vincent 5406421 (CA). english_overrides.tsv: Ben Shemen Youth Village (295507) and Moshav Merhavya (294259) named apart from their namesakes 1 km away instead of being merged.
- Wikidata: fetch_wikidata_hebrew.py (the only networked step) queries WDQS for P1566 -> he label of the 66,078 bundled/merged ids without a Hebrew name; pinned snapshot wikidata_hebrew.tsv (9,794 labels, 317 KB). Build: overrides > GeoNames > Wikidata. wikidata_label() drops Hebrew-Wikipedia disambiguation (trailing parenthesis, after a comma, city before a slash) and refuses non-Hebrew labels (10). wikidata_for_places() refuses names already used for something else in the region (Wikidata gives some ids to the parent city's or state's item: Harrow->לונדון, Sparks->נבדה, Yamada->איווטה; 10 refused, 2 of them right and added to hebrew_overrides.tsv with Stratford NJ, whose label reads Stanford). **Added: 9,753 Hebrew names (5,796 -> 15,552).** Checked by hand: a random sample of 40, all 16 Israeli additions, and the 36 groups where a Wikidata name equals another place's Hebrew name in the same country (mostly homophones like Tempe/Tampa).
- scripts/geonames/README.md rewritten as the full rebuild guide (quick start, prerequisites, every input/table, pipeline steps 1-10, outputs, refreshing GeoNames and Wikidata, tests, checks, licences). THIRD_PARTY_NOTICES.md + its generator credit Wikidata (CC0) and list place_overrides.tsv.

**Sizes:** assets 4,693,319 -> 4,924,812 bytes (hebrew.tsv 131,443 -> 363,899; places.txt 4,429,483 -> 4,427,912; aliases.tsv 461). Release APK (unsigned): base 463eb19 7,178,580 -> 11c4fee 7,260,089 (+81,509). Both in the evidence folder.

**Verification**
- python3 -m unittest test_build_city_data: 30 tests OK (new: merge, merge rules, place overrides + checks, Wikidata fallback/precedence, labels, wrong-match refusal, stale snapshot). Fixture adds Qalya, Tse'elim/Eilat, Stone rows and test tables.
- Rebuild from committed inputs (--out /tmp) is byte-identical to the committed asset (all 6 files); hashes in asset-sha256-11c4fee.txt.
- Gate ./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug: BUILD SUCCESSFUL (gate-11c4fee.log; 1,127 tests, 0 failures, 8 skipped). Screenshots re-recorded on purpose: settings_city_picker_results_en_light (one Pennsylvania row), _he_dark (Springfield OR in Hebrew), settings_city_picker_saved_he_dark (Londonderry County Borough now דרי). gate-35f2ec9.log is the earlier run that flagged them.
- Kotlin tests: CityRepositoryTest.nearDuplicatesAreOneEntry, aCitySavedWithAMergedIdReadsAsThePlaceThatStayed, placesWithoutAGeoNamesHebrewNameHaveWikidatas; CityPickerViewModelTest.aCitySavedWithAMergedIdShowsAsSaved.
- Emulator (own headless AVD, API 36.1): installed the pre-change debug build (TASK-81 bff86eb, same data as master), saved the Springfield CDP (4561407) and Talmon's STLMT entry (281661) (00-base-en-springfield.png shows the two PA rows), upgraded to 11c4fee: 01-en-springfield.png one PA row marked Saved; 02-en-talmon.png one Talmon, Saved; 03-he-saved-cities.png/.xml the saved cities read ספרינגפילד / טלמון (neither entry had a Hebrew name before); 04-he-herzliya-pituah.png Wikidata name הרצליה פיתוח; 05-he-springfield.png/.xml Springfield OR now in Hebrew. No crashes in logcat.
- Analysis scripts/output: work/ (groups.py, samecounty.py, wd_check.py, wd_israel.txt, wd_country_collisions.txt, he_collisions.txt; the last was taken before the wrong-match rule and still lists Harrow).

Store listing: no change (the city picker is not a store screenshot; 8_cities.png shows New York and London, whose names are unchanged; the store text makes no claim this affects). Only the Roborazzi baselines changed. Handover: backlog/handover/TASK-82.md (4 drafts: stale third-party notices, more copied-population ghosts, Israeli Wikidata names to review, same place under two English names).

Coordinator, merge 2026-12-16: reviewed the code and a sample of the Wikidata names. Handover drafts filed as DRAFT-57..60.

CI run 49836073859 passed on master.
<!-- SECTION:NOTES:END -->
