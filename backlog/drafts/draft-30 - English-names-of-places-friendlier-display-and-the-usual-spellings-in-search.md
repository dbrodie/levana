---
id: DRAFT-30
title: 'English names of places: friendlier display and the usual spellings in search'
status: Draft
assignee: []
created_date: '2026-12-16T12:14:58Z'
updated_date: '2026-12-16T12:20:14Z'
labels:
  - city-picker
  - data
  - search
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Merges DRAFT-29 into DRAFT-30 (2026-12-16). Both found in TASK-57.17 (standard city picker, GeoNames data). Two sides of one problem: GeoNames' English names for Israeli places use BGN transliteration with romanization marks, so they look odd and don't match how people type them.

1. Display: English names show transliteration marks and unusual spellings.
- Israeli places: 'Kfar H̱abad', 'Mevo H̱amma' (H with macron below, U+0331), 'Kefar ‘Eẕyon', 'Qiryat Arba‘', 'Miẕpé Yeriẖo'. Search still finds them (the normalizer folds the marks), but the text looks wrong.
- Elsewhere, a few odd names: Puyang shown as 'Pujiang'; 'City of Taguig' instead of Taguig.

2. Search: a usual English spelling misses a place GeoNames spells with its transliteration and no English alternate name. Search matches whole words and word prefixes, so 'Kochav Yaakov' misses Kokhav Ya‘aqov (8,194 people); also 'Beit Aryeh' (Bet Arye), 'Mitzpe Yericho' (Miẕpé Yeriẖo), 'Maale Efraim', 'Maale Michmash', 'Neve Tzuf', 'Kfar Tapuach', 'Maskiot', 'Matityahu'. The Hebrew name always finds them. Found by checking ~130 common spellings of communities in Judea and Samaria against the asset (script: /Users/daniel/.paseo/evidence/task-57.17/judea-samaria/find.py). The same applies to the rest of Israel (Kefar/Kfar, Qiryat/Kiryat, Ẕ/Tz, H̱/Ch).

Proposals (to decide in review):
- Display: in scripts/geonames/build_city_data.py, strip romanization marks (macron below, dot below, ‘ ’ ʻ) from English display names; where GeoNames has an English alternate name for a place, prefer it; add the few clearly wrong names to english_overrides.tsv (added in TASK-57.17 for e.g. Beitar Illit).
- Search: fold common transliteration variants on both sides of the match in CityNormalizer/normalize() (k/q, kh/ch, tz/z/ẕ, single/double letters, final h, bet/beit, kefar/kfar, qiryat/kiryat), or add the usual spellings as extra search keys in the data script. Measure the effect on result quality (no flood of wrong matches) and on asset size first; re-run the ~130-spelling check as the acceptance test.
<!-- SECTION:DESCRIPTION:END -->
