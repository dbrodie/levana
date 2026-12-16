---
id: TASK-81
title: Same-named places in one region cannot be told apart
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T12:14:58Z'
updated_date: '2026-12-16T15:03:28Z'
labels:
  - city-picker
  - data
dependencies: []
priority: low
type: enhancement
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Results show "Region, Country" to tell same-named places apart, but a few still read identically. For example, Pennsylvania has two Springfields (4561407, 7259029), both "Springfield / Pennsylvania, United States", so the user cannot tell which is which. Found in TASK-57.17; CityRepositoryTest asserts order rather than unique labels for this reason. (A similar Hebrew case, West Springfield, MA carrying GeoNames' Hebrew name "ספרינגפילד", was fixed in the override table.)

Proposal: when two results would show the same name and "Region, Country", add the county (GeoNames admin2, a small extra column) to those rows only.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 When two search results would show the same name and 'Region, Country', those rows (only those) also show the county (GeoNames admin2), so the California Brentwoods read differently; other rows are unchanged (owner, 2026-12-16: near-duplicates in one county, like the Pennsylvania Springfields, move to the follow-up task)
- [x] #2 The admin2 data comes from the checked-in reproducible data script; asset size change recorded; generator and search tests cover it
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Generator: pin admin2Codes.txt (same 2026-12-16 download dir; sources.sha256). Keep each place's GeoNames admin2 key; clear it for places relabelled to Israel (Judea and Samaria, Jerusalem lists, or IL places moved to IL.WE) since their county belongs to the old region. Group places by (shown name, country, admin1) in English and in Hebrew (Hebrew name, else English); for each group of 2+ whose county names differ, write the members' counties to a new small asset counties.tsv (id, English county, Hebrew county or empty). English county = admin2Codes name (Israeli ones without romanization marks, like place names); Hebrew = best GeoNames 'he' alternate of the admin2 id. places.txt format unchanged.
2. Kotlin: parse counties.tsv in CityRepository (lazy, small); search() gives each result a 'place' line; results whose name + 'Region, Country' equal another result's get 'County, Region, Country' (Hebrew county, else Latin, in the Hebrew UI). CityPickerViewModel uses it. Other rows unchanged.
3. Tests: Python fixture rows for a colliding pair (+ a unique name and an Israeli case) and expected output; Kotlin: Pennsylvania Springfields read differently in English and Hebrew, a unique name/other rows unchanged; ViewModel row.
4. Regenerate asset, README, record asset/APK size; gate incl. verifyRoborazziDebug; Python tests; emulator Springfield search en/he; evidence in /Users/daniel/.paseo/evidence/task-81/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
**Tested commit:** bff86eb (branch task-81-same-named-places). Evidence: /Users/daniel/.paseo/evidence/task-81/.

**Finding: the example pair can't be told apart by county.** GeoNames puts both Pennsylvania Springfields in Delaware County (admin2 045, same admin3). 4561407 is Springfield CDP and 7259029 is Springfield Township around it, 1.4 km apart. So they still read alike in English. In Hebrew they already differ: 'ספרינגפילד' vs 'Springfield'. AC #1 is implemented as specified but is left unticked because its example is not met. Overall: 447 groups of same-named places share a region; the county tells apart 291 fully and 4 partly; 152 share a county or have none (28 of them are near-duplicates within 5 km). Follow-up proposed in backlog/handover/TASK-81.md (owner decision).

**What changed**
- Generator: admin2Codes.txt is pinned in sources.sha256 (downloaded 2026-12-16, added to ~/.cache/levana-geonames/2026-12-16). Each place keeps its admin2 key; a place relabelled to an Israeli region (Judea and Samaria / Jerusalem lists, unchanged) loses it. New asset counties.tsv (id, English county, Hebrew county or empty). It covers places that share their shown name (English, or Hebrew else English) with another place in the same country and admin1, where the group's counties differ: 596 places, 36 with a Hebrew county. Israeli county names are shown without romanization marks. places/hebrew/regions/zones are byte-identical to before; TASK-80 folding is untouched.
- App: CityRepository.search gives each result a place line (placeLines). Results whose name + 'Region, Country' equal another result's show 'County, Region, Country' (Hebrew UI: the Hebrew county, else the Latin one). All other rows are unchanged. CityPickerViewModel uses it.

**Sizes:** counties.tsv 14,096 bytes (6,165 compressed in the APK). Release APK (unsigned): base f62a996 7,172,282 → branch bff86eb 7,178,580 bytes (+6,298). Both APKs are in the evidence folder.

**Verification**
- python3 -I scripts/geonames/test_build_city_data.py: 24 tests OK. New fixture rows: the Brentwood CA pair (told apart, one Hebrew county), the PA Springfield pair (same county → none), and admin2Codes.txt. New tests: counties output, relabelled places lose their county, and counties_to_show rules (Hebrew-only collisions, same county, missing county, unique name).
- The rebuild from the pinned download writes the committed asset.
- ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug: BUILD SUCCESSFUL (exit 0). No screenshot changes.
- New Kotlin tests: CityRepositoryTest.placesAlikeInNameAndRegionAlsoShowTheirCounty (Brentwood CA in English and Hebrew; Brentwood TN unchanged; PA Springfields documented); onlyResultsThatReadAlikeGetTheirCounty (placeLines rules); Springfield rows unique in their region unchanged; and a CityPickerViewModelTest row.
- Emulator (own headless emulator, API 36.1, debug build of bff86eb): 01-en-springfield.png (PA pair alike, as above); 02-en-brentwood.png ('Contra Costa County, California, United States' / 'Los Angeles County, California, United States', other rows unchanged); 03-he-brentwood.png ('Contra Costa County, קליפורניה, ארצות הברית' / 'לוס אנגלס, קליפורניה, ארצות הברית'); 04-he-springfield.png/.xml. No crashes in logcat.
- Limitation: Hebrew county names from GeoNames are sometimes just the city name ('לוס אנגלס'); see the handover.

Coordinator, merge 2026-12-16: owner accepted the county change as is; AC #1 reworded to the Brentwood example. Near-duplicates (Springfields, duplicated Israeli settlements), Wikidata Hebrew names and the rebuild guide moved to TASK-82 (owner request). Handover draft on Hebrew county names filed as DRAFT-56.

CI run 49826272080 passed on eddf9c8 (master).
<!-- SECTION:NOTES:END -->
