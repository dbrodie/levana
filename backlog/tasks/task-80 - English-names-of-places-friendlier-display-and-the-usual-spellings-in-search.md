---
id: TASK-80
title: 'English names of places: friendlier display and the usual spellings in search'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T12:14:58Z'
updated_date: '2026-12-16T13:14:12Z'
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
- [x] #1 English display names have no romanization marks (macron below, dot below, ʻ ‘ ’); GeoNames' English alternate name is used where it has one; clearly wrong names are fixed in english_overrides.tsv; the asset stays reproducible from the data script
- [x] #2 Usual English spellings find Israeli places (Kochav Yaakov, Beit Aryeh, Mitzpe Yericho, Maale Efraim, Neve Tzuf, Kfar Tapuach, Kiryat/Qiryat, Kfar/Kefar): the ~130-spelling check from TASK-57.17 passes, with the before/after numbers recorded
- [x] #3 Results don't fill with wrong matches (measured on a set of common searches) and the asset size change is recorded; generator and search unit tests cover the new folding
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
**Tested commit:** 7b244ab (branch task-80-english-place-names). Evidence: `/Users/daniel/.paseo/evidence/task-80/`.

**What changed**
- Display (build_city_data.py, Israeli places only): with no preferred English name, the script uses an English alternate that is the same name in a more usual spelling: equal under `fold()` and with no more romanization marks, first in GeoNames' order (Kfar H̱abad → Kfar Chabad, Kefar ‘Eẕyon → Kfar Etzion, Qedumim → Kedumim; Tiberias is not replaced by Teverya, Ashkelon not by Ashqelon). Then all diacritics are dropped, and ‘ ’ ` ʻ ʼ are dropped at a word's edge and written ' inside a word (Miẕpé Yeriẖo → Mizpe Yeriho, Qiryat Arba‘ → Qiryat Arba, Giv‘at Ze’ev → Giv'at Ze'ev). 862 Israeli names change, and none has a mark left (`display-changes.tsv`). GeoNames' own spelling stays a search key. Outside Israel, names keep GeoNames' spelling: dot below is a Vietnamese tone mark, macrons are Arabic transliteration in Arab countries, and ’ is a real apostrophe in "Governor’s Harbour".
- english_overrides.tsv: Taguig, Muntinlupa and Sammamish (GeoNames: "City of …"), Milford, CT ("City of Milford (balance)"), Nof HaGalil (GeoNames: Naẕerat ‘Illit, renamed in 2019; its Hebrew name was already נוף הגליל), Tene Omarim (GeoNames: ’Omarim), and Nokdim (pinned, because the alternate "Nokedim" would otherwise replace it).
- Puyang/Pujiang: the name is not wrong. 1798425 is the seat of Pujiang County, Zhejiang. Its population (3.59 M, Puyang City's) is wrong, so it ranks above Puyang, Henan. Left as is; proposed as a draft in the handover.
- Search, approach (a) limited to Israeli places: `fold()` (Python) = `CityNormalizer.fold()` (Kotlin), applied to normalized text, Latin words only. Rules: q, c → k; w → v; kh → h (so ch, kh and H̱ all fold to h); tz, ts → z; th → t; ei → e; initial yi → i, any other y → i; doubled letters become single; a final h after a vowel is dropped; an e between two consonants is dropped. Both sides check the shared fixture `testdata/fold_cases.tsv`. CityTable builds a second, small key string at load: the folded Latin keys of the IL places (~1,900). Each Latin query also scans it with `foldQuery()`: fold(query) plus the folded start of what the last, partly typed word may become, so typing never shows a gap (Koc→ko/koh, Tapuac→tapua, Rec→rh, Mit→miz, Ke→k, Y→i). A folded match ranks like an alternate spelling (+2). The asset format is unchanged and keys are not folded in the asset.

**Measurements** (`search_check.py` emulates CityTable.search over the asset, with the generator's normalize/fold. `flood.py` compares every prefix of 93 common worldwide searches, 696 typed prefixes in all.)
- Israeli spelling check (an Israeli place in the top 5): TASK-57.17's 130 Judea and Samaria spellings went from 102 to 122. 172 spellings for the rest of Israel went from 142 to 168. Total 244/302 → 290/302 (`before-check.txt`, `after-check.txt`). The 12 still missed: 5 are not in GeoNames (Shilo, Pnei Hever, Beit Haggai, Metzoke Dragot, Kerem BeYavne). 3 have population 0 behind same-named places elsewhere (Carmel, Kalya, Roi). 2 are other names (Maale Michmash = GeoNames Mikhmas; Nazareth Illit = old name). 2 are bad test inputs (Kisarya, Moshav Matityahu). All are in the handover.
- Folding every place (global (a)), measured and rejected. It found 289/302, but the first result changed at 132 of the 696 prefixes ("Ne" → Nanjing, "Chi" → Hyderabad, "Zu" → Tsu, "Holl" → Holon). The top 10 changed at 307, and a result of today's search dropped out at 220 ("Manc" lost Manchester) (`flood-after-global.txt`).
- Israeli places only, without the rank penalty: the first result changed at 4 prefixes ("Cherr" → Herzliya, "Charl" → Har'el, "Holl" → Holon, "Gate" → Gat).
- Chosen (Israeli places only, a folded match ranks as an alternate): the first result changed at 0 of 696 prefixes. The top 10 changed at 10, each by Israeli places joining the tail ("Kyi" → Kiryat Gat…, "Khaba" → Kfar Chabad, "Nice" → Bet Neqofa). At 10 short prefixes, a tail result left the 50-result cap. London, New York, Paris, Springfield, Moscow, Sao Paulo, Zurich and the 86 others keep their first three results; only the counts for Zurich (+4), Rome (+2) and Nice (+1) grew, by Israeli places ranked last (`flood-after-scoped.txt`, `after-check.txt`). Approach (b) was not needed.
- Typing: for every spelling found, each prefix was checked on the way. A place drops out after having been listed at 1 of 2,578 prefixes ("Bei" for Bet Shemesh, rank 79 behind Beijing and the others; this was the same before) (`typing-after.txt`).
- Asset: places.txt 4,431,471 → 4,429,483 bytes (−1,988; gzip −9: 1,294,169 → 1,293,678, −491). hebrew/regions/zones unchanged. Release APK (debug-signed, both builds with the same one-line timing log): base 4777f19 7,176,234 → branch 7,175,722 bytes (−512). The rebuild from the pinned download (~/.cache/levana-geonames/2026-12-16) is byte-identical to the committed asset.
- Keystroke search time, release build on the emulator. As in TASK-57.17: CityRepository timing per query, typing and deleting "Jerusalem", "Beitar", "Springfield", "Kochav" and "London" key by key, 71 searches each. Base 4777f19: median 11 ms, p90 21 ms, max 69 ms. Branch: median 9 ms, p90 15 ms, max 41 ms (`keystroke-base.txt`, `keystroke-branch.txt`). This is no slower, within noise. The extra folded scans cover only ~1,900 Israeli rows. Load time of the folded index was not measured separately (it folds ~1,900 rows' keys once, off the main thread).

**Gate on 7b244ab:** `./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug`: BUILD SUCCESSFUL (`gate.log`). 1110 unit tests, 0 failures, 8 skipped (the opt-in store screenshots). Python: `python3 -I scripts/geonames/test_build_city_data.py`: 19 tests OK.
- New and changed tests. Python: shared fold fixture, usual vs GeoNames spellings, and Israeli display names (alternate chosen, Ashkelon kept, marks stripped, São Paulo kept, Taguig override); the sample gained Kfar Chabad, Ashkelon, Mizpe Yeriho, Kokhav Ya'aqov, Taguig and São Paulo. Kotlin: CityNormalizerTest (fold fixture, spellings meet, partial-word alternatives); new CityTableTest on a small table (usual spellings find GeoNames' romanization, typing key by key never loses the place, a folded match ranks below an as-typed match elsewhere ("Cherr" → Cherry Hill before Herzliya, "Koch" → Kochi before Kokhav Ya'aqov), and only Israeli rows are folded); CityRepositoryTest on the asset (17 usual spellings → the right place first; London, New York, Paris, Springfield, Moscow, Sao Paulo, Zurich, Cherry Hill, "Cherr", Gateshead, Chicago and "Manc" keep their first result; no Israeli name has marks; Taguig).

**Emulator** (own headless emulator, API 36.1; debug build of 7b244ab, `apk-debug-7b244ab.apk`; screenshots in `emulator/`):
- English (10–16): Kochav Yaakov → Kokhav Ya'aqov; Kfar Chabad → Kfar Chabad; Kiryat Arba → Qiryat Arba; Tzfat → Safed (all in Israel); London → London, England first; Rechovot → Rehovot; Mitzpe Yericho → Mizpe Yeriho.
- Hebrew UI (30–34, Latin queries): כוכב יעקב, כפר חב״ד, קריית ארבע and צפת read "יהודה ושומרון, ישראל" / "מחוז המרכז, ישראל" / "מחוז הצפון, ישראל", and London reads לונדון / אנגליה, בריטניה. Hebrew-script queries were not typed on the emulator (adb cannot type Hebrew). Hebrew keys are not folded, and the unit tests cover them.
- No crashes in the crash buffer.

**Limitations:** Folding is for Israeli places only. Arabic transliterations elsewhere (Ḩ, ā) keep GeoNames' spelling. A few chosen English alternates are lower-case GeoNames entries (e.g. "Hahotrim"). Remaining misses are listed above and in `backlog/handover/TASK-80.md` (2 proposed drafts: Puyang's population; Israeli communities the usual spelling still misses).

**Store listing:** no label. No store screenshot shows an Israeli place's English name with marks or a search, and the store text makes no claim about spellings.

2026-12-16 coordinator: handover drafts filed as DRAFT-40 DRAFT-41 .

2026-12-16 coordinator: merged; local gate passed (--no-daemon); generator tests pass; CI on master passed (run 49804085462).
<!-- SECTION:NOTES:END -->
