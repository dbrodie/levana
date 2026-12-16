---
id: TASK-84
title: >-
  City data: check Israeli Wikidata Hebrew names; merge the same place listed
  under two names
status: To Do
assignee: []
created_date: '2026-12-16T15:39:42Z'
updated_date: '2026-12-16T15:45:16Z'
labels:
  - city-picker
  - data
  - hebrew
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner, 2026-12-16: promoted DRAFT-59 and DRAFT-60 into this one task (both found during TASK-82; both edit scripts/geonames overrides and the merge step).

Part A (was DRAFT-59): 16 Israeli places got their Hebrew name from Wikidata (/Users/daniel/.paseo/evidence/task-82/work/wd_israel.txt): סנהדריה המורחבת, מוסררה, אום ח׳אלד, קדימה, פיק, תל שמרון, הדר הכרמל, קריית אונו, הרצליה פיתוח, פסגת זאב, גילה, קריית היובל, נווה יעקב, נחליאל, חומש, ארגמן. Shimron (293492) gets 'תל שמרון', the archaeological tel; the moshav is 'שמרון'. Check each against an authoritative source (Israel Central Bureau of Statistics locality names, or Hebrew Wikipedia's article for the place, matching coordinates) and correct wrong ones in scripts/geonames/hebrew_overrides.tsv (takes precedence over Wikidata). Also confirm each GeoNames entry is the place the name describes (e.g. Fiq 170378, Qadima 12277016, Homesh).

Part B (was DRAFT-60): TASK-82 merges only places with the same English name, so GeoNames duplicates spelled differently stay two rows, and some now read alike in Hebrew. Examples (/Users/daniel/.paseo/evidence/task-82/work/he_collisions.txt): Herzliya Pituah (8478264 'הרצליה פיתוח' and another entry 'הרצליה פתוח'; 04-he-herzliya-pituah.png), Nahali'el / Nahliel (282604 / 8199391), Argaman / Nahal Argaman (284902 / 282609), Peterhof / Petrodvorets (510291 / 510225), Londonderry / Londonderry County Borough (2643736 / 2643734), Lexington / Lexington-Fayette KY, and GeoNames' old sub-entries such as 'Talmon B' and 'Talmon C' (02-en-talmon.png). Coordinator's design: extend the automatic merge to places in one region within 6 km whose names are alike (fold()-equal English names, or the same Hebrew name), keep the more populous, and handle the rest (e.g. Talmon B/C, Londonderry, Lexington) with 'merge' lines in scripts/geonames/place_overrides.tsv with a reason each; dropped ids stay as aliases. Different places that merely share a Hebrew name must not be merged; list the automatic merges for review.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Each of the 16 Israeli Wikidata names is checked against an authoritative source and recorded (source per name); wrong ones are fixed in hebrew_overrides.tsv (Shimron at least)
- [ ] #2 Same-place duplicates under different names are merged into one entry (the examples above), automatically where names are alike within 6 km and by reasoned override lines otherwise; dropped ids resolve through aliases; the full list of new merges is recorded for review and contains no distinct places
- [ ] #3 README rebuild guide updated; generator and Kotlin tests cover the new merges; asset rebuilds byte-identically; size change recorded; emulator check of Herzliya Pituah, Nahali'el and Talmon in English and Hebrew
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Coordinator: DRAFT-60 archived, folded into this task. Queued after TASK-83 (both change scripts/geonames/build_city_data.py and the asset).
<!-- SECTION:NOTES:END -->
