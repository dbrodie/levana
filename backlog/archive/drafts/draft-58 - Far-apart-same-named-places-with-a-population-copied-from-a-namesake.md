---
id: DRAFT-58
title: Far-apart same-named places with a population copied from a namesake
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
Found during TASK-82. GeoNames sometimes gives a second, far-away place of the same name the
population of the real town, so both pass the 5,000 floor. TASK-82 dropped the clear cases in
one county (Stone in Kent, Red Hill SC, Vincent CA; `scripts/geonames/place_overrides.tsv`).
More pairs with an identical population remain, in different counties, so TASK-81 shows each
with its county and they don't read alike: for example Lee Acres NM (5475667 Bernalillo County
/ 5475668 San Juan County, both 5,858), Borup, Lystrup and Svenstrup in Denmark, Dondo and
Cambundi in Angola, Komárno SK, Bahawalnagar and Talagang PK, Kahrīzak and Kīā Kolā IR, and
Shiloh PA (11,218 / 11,217). One of each is probably a hamlet that should not be bundled. The
list (154 pairs in the same county or with the same population, more than 6 km apart; 86 of
them in China, where GeoNames has no counties) can be rebuilt with
/Users/daniel/.paseo/evidence/task-82/work/samecounty.py (output samecounty.txt beside it).
Proposal: owner decides whether to review these by hand (`drop` lines with a reason), or to
leave them, since each is shown with its county.
<!-- SECTION:DESCRIPTION:END -->
