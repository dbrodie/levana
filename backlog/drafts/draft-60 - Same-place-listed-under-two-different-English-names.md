---
id: DRAFT-60
title: Same place listed under two different English names
status: Draft
assignee: []
created_date: '2026-12-16T15:39:42Z'
labels:
  - city-picker
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-82. The TASK-82 merge only joins places with the same English name, so
GeoNames' duplicates spelled differently stay two rows, and with Wikidata Hebrew names some now
read alike in Hebrew. Seen on the emulator and in
/Users/daniel/.paseo/evidence/task-82/work/he_collisions.txt: Herzliya Pituah (8478264, Hebrew
from Wikidata "הרצליה פיתוח", and another entry "הרצליה פתוח"; 04-he-herzliya-pituah.png),
Nahali'el / Nahliel (282604 / 8199391), Argaman / Nahal Argaman (284902 / 282609), Peterhof /
Petrodvorets (510291 / 510225), Londonderry / Londonderry County Borough (2643736 / 2643734),
Lexington / Lexington-Fayette KY. Also GeoNames' old sub-entries of settlements such as
"Talmon B" and "Talmon C" (02-en-talmon.png). Proposal: owner decides whether to merge these by
hand (`merge` lines in scripts/geonames/place_overrides.tsv, which keep the old ids as aliases)
or to extend the automatic merge to places within 6 km whose names are alike (fold()-equal or
sharing a Hebrew name).
<!-- SECTION:DESCRIPTION:END -->
