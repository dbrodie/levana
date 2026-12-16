---
id: DRAFT-59
title: Review Wikidata Hebrew names of Israeli places
status: Draft
assignee: []
created_date: '2026-12-16T15:39:42Z'
labels:
  - city-picker
  - data
  - hebrew
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-82. 16 Israeli places got their Hebrew name from Wikidata
(/Users/daniel/.paseo/evidence/task-82/work/wd_israel.txt). Most are right (פסגת זאב, גילה,
קריית אונו, הרצליה פיתוח, חומש, נחליאל). One looks doubtful: Shimron (293492, Northern
District) gets "תל שמרון", the archaeological tel, while the moshav is "שמרון". GeoNames'
entry may be either. Proposal: a native speaker checks the 16 names and corrects any in
`scripts/geonames/hebrew_overrides.tsv` (which takes precedence over Wikidata).
<!-- SECTION:DESCRIPTION:END -->
