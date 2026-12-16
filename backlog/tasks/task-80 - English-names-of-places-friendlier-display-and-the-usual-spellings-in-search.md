---
id: TASK-80
title: 'English names of places: friendlier display and the usual spellings in search'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T12:14:58Z'
updated_date: '2026-12-16T12:39:38Z'
labels:
  - city-picker
  - data
  - search
dependencies: []
priority: medium
type: enhancement
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Merges DRAFT-29 into DRAFT-30 (2026-12-16). Both found in TASK-57.17 (standard city picker, GeoNames data). Two sides of one problem: GeoNames' English names for Israeli places use BGN transliteration with romanization marks, so they look odd and don't match how people type them.

1. Display: English names show transliteration marks and unusual spellings.
- Israeli places: 'Kfar H̱abad', 'Mevo H̱amma' (H with macron below, U+0331), 'Kefar ‘Eẕyon', 'Qiryat Arba‘', 'Miẕpé Yeriẖo'. Search still finds them (the normalizer folds the marks), but the text looks wrong.
- Elsewhere, a few odd names: Puyang shown as 'Pujiang'; 'City of Taguig' instead of Taguig.

2. Search: a usual English spelling misses a place GeoNames spells with its transliteration and no English alternate name. Search matches whole words and word prefixes, so 'Kochav Yaakov' misses Kokhav Ya‘aqov (8,194 people); also 'Beit Aryeh' (Bet Arye), 'Mitzpe Yericho' (Miẕpé Yeriẖo), 'Maale Efraim', 'Maale Michmash', 'Neve Tzuf', 'Kfar Tapuach', 'Maskiot', 'Matityahu'. The Hebrew name always finds them. Found by checking ~130 common spellings of communities in Judea and Samaria against the asset (script: /Users/daniel/.paseo/evidence/task-57.17/judea-samaria/find.py). The same applies to the rest of Israel (Kefar/Kfar, Qiryat/Kiryat, Ẕ/Tz, H̱/Ch).

Approach (owner reviewed and approved 2026-12-16; search option (a) preferred, (b) only as a fallback if (a) measurably floods results):
- Display: in scripts/geonames/build_city_data.py, strip romanization marks (macron below, dot below, ‘ ’ ʻ) from English display names; where GeoNames has an English alternate name for a place, prefer it; add the few clearly wrong names to english_overrides.tsv (added in TASK-57.17 for e.g. Beitar Illit).
- Search: fold common transliteration variants on both sides of the match in CityNormalizer/normalize() (k/q, kh/ch, tz/z/ẕ, single/double letters, final h, bet/beit, kefar/kfar, qiryat/kiryat), or add the usual spellings as extra search keys in the data script. Measure the effect on result quality (no flood of wrong matches) and on asset size first; re-run the ~130-spelling check as the acceptance test.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 English display names have no romanization marks (macron below, dot below, ʻ ‘ ’); GeoNames' English alternate name is used where it has one; clearly wrong names are fixed in english_overrides.tsv; the asset stays reproducible from the data script
- [ ] #2 Usual English spellings find Israeli places (Kochav Yaakov, Beit Aryeh, Mitzpe Yericho, Maale Efraim, Neve Tzuf, Kfar Tapuach, Kiryat/Qiryat, Kfar/Kefar): the ~130-spelling check from TASK-57.17 passes, with the before/after numbers recorded
- [ ] #3 Results don't fill with wrong matches (measured on a set of common searches) and the asset size change is recorded; generator and search unit tests cover the new folding
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Analysis first (pinned download in ~/.cache/levana-geonames/2026-12-16 rebuilds today's asset byte for byte; checks in /Users/daniel/.paseo/evidence/task-80/):
- A Python emulation of CityTable.search over the asset (search_check.py) runs TASK-57.17's 130 Judea and Samaria spellings plus 172 spellings for the rest of Israel (an Israeli place in the top 5), and a flood check (flood.py): 93 common worldwide searches, every prefix typed on the way (696), top 10 and result counts against today's search.
- Baseline: 102/130 and 142/172 (244/302).
- Folding transliteration variants for every place (global (a)) floods: the first result changes in 125 of the 696 prefixes ("Ne" → Nanjing, "Chi" → Hyderabad, "Zu" → Tsu), top 10 in 302, and results go missing (Manchester at "Manc"). So the fold applies to Israeli places only, and a match that needs it ranks like an alternate spelling: first result changed in 0 of 696, top 10 in 8 (an Israeli place joins the tail), 288/302 found.

Search (approach (a), scoped to Israeli places):
1. `fold()` in build_city_data.py = `CityNormalizer.fold()` on normalized text, Latin words only: q→k, c→k, w→v, kh→h (so ch/kh/ẖ all h), tz/ts→z, th→t, ei→e, initial yi→i, other y→i, doubled letters single, final h after a vowel dropped, e between two consonants dropped (Kefar/Kfar, Shemona/Shmona, Beraq/Brak, Ẕefat/Tzfat). Shared fixture testdata/fold_cases.tsv for both.
2. Query side (Kotlin only): fold(query) plus alternatives for the last, partly typed word (…k → …h for "Koc"/"Kokh", …t → …z for "Mit"/"Mitz", consonant+e → drop the e for "Ke"/"Kef", y → i), so typing never shows a gap.
3. CityTable: a second, small key string with the folded keys of Israeli places (country IL, ~1,900 rows, built at load); each search also scans it with the folded queries, and such matches rank like an alternate spelling (+2). Worldwide places and the asset format are unchanged.

Display (build_city_data.py, Israeli places only):
4. English name: override, else GeoNames' preferred English name, else an English alternate that is the same name in another spelling (equal under fold(); GeoNames' order), so Kfar H̱abad → Kfar Chabad but not Tiberias → Teverya or Qarne Shomeron → Ginnot Shomeron; else GeoNames' name.
5. Then without romanization marks: all combining marks dropped (H̱, ẖ, ẕ, ṭ, é, ā…), ‘ ’ ` ʻ ʼ dropped at the edge of a word and written ' inside one (Ma'ale, Be'er, Ze'ev). GeoNames' own spelling stays a search key. Worldwide names keep GeoNames' spelling (Vietnamese dot below, Arabic transliteration in Arab countries, real apostrophes).
6. english_overrides.tsv: City of Taguig/Muntinlupa/Sammamish, City of Milford (balance); Nof HaGalil (Naẕerat ‘Illit, renamed 2019; Hebrew already נוף הגליל); Tene Omarim (GeoNames: ’Omarim). Puyang: checked, see notes.

Tests and gate:
7. Python: fold fixture, display names (marks, alternates, overrides), expected output regenerated; byte-identical rebuild.
8. Kotlin: CityNormalizerTest (fold fixture, query alternatives); a CityTable ranking test on a small table (folded matches only for Israeli rows, rank like alternates, worldwide order unchanged); CityRepositoryTest on the asset (usual spellings, worldwide first results, Israeli display names without marks).
9. Regenerate the asset; README; record before/after numbers, asset and APK size; gate incl. verifyRoborazziDebug; release keystroke timing on the emulator; English and Hebrew emulator searches (Kochav Yaakov, Kfar Chabad, Kiryat Arba, Tzfat, London).
<!-- SECTION:PLAN:END -->
