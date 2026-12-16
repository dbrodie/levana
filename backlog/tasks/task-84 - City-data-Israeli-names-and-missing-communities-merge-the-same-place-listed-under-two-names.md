---
id: TASK-84
title: >-
  City data: Israeli names and missing communities; merge the same place listed
  under two names
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T15:39:42Z'
updated_date: '2026-12-16T15:58:49Z'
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
- [ ] #4 Shilo, Pnei Hever, Beit Haggai, Metzoke Dragot and Kerem BeYavne are found in English and Hebrew search, from a checked-in additions file with a source per line; Ro'i and Kalya read by their current names; an exact search for Carmel lists the Israeli Carmel in the top 5; search_check.py re-run and the before/after count recorded
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Coordinator: DRAFT-60 archived, folded into this task. Queued after TASK-83 (both change scripts/geonames/build_city_data.py and the asset).

Owner, 2026-12-16: finish the city-name data work, not perfection. DRAFT-41 folded in as Part C (critical for Israeli users). DRAFT-40 (Puyang population) and DRAFT-58 (far-apart namesakes with copied population) are not critical and stay drafts.

Part C (was DRAFT-41, evidence /Users/daniel/.paseo/evidence/task-80/after-check.txt and search_check.py): after TASK-80, 290 of 302 usual Israeli spellings find the right place in the top 5. Fix the ones that matter: (1) add the communities missing from GeoNames as populated places (Shilo, Pnei Hever, Beit Haggai, Metzoke Dragot, Kerem BeYavne) through a small checked-in additions file with English and Hebrew names, coordinates from an authoritative source (CBS locality list or the Hebrew Wikipedia article) and a source per line; they need stable ids that cannot collide with GeoNames ids, region Judea and Samaria / district as appropriate, zone Asia/Jerusalem; (2) name the 'Nahal X' entries by the community's current name (Ro'i, Kalya) in english_overrides.tsv; (3) make Israeli places with population 0 rank near the top on an exact name match (e.g. Carmel), without pushing real cities down for partial matches. Leave the not-usual spellings (Kisarya, 'Moshav Matityahu') as they are.
<!-- SECTION:NOTES:END -->
