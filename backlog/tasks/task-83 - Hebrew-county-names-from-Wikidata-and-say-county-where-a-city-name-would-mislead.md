---
id: TASK-83
title: >-
  Hebrew county names: from Wikidata, and say 'county' where a city name would
  mislead
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T14:55:23Z'
updated_date: '2026-12-16T16:04:44Z'
labels:
  - city-picker
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-81. In the Hebrew UI, a county's name is GeoNames' `he` name for the county, else the English one (36 of 596 bundled counties have a Hebrew name). Some Hebrew names drop the word for county: Brentwood, Los Angeles County reads "לוס אנגלס, קליפורניה, ארצות הברית" in Hebrew, which looks like a city. Others have it ("מחוז קוק", "מחוז נסאו"). Evidence: /Users/daniel/.paseo/evidence/task-81/03-he-brentwood.png; the list is in app/src/main/assets/geonames/counties.tsv (third column). Proposal: a small county override table in scripts/geonames (like region_overrides.tsv), or prefix "מחוז" when the Hebrew county name equals the Hebrew name of the county's main city. Low priority.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 County (admin2) Hebrew names come from Wikidata (by GeoNames id, P1566) through the same pinned-snapshot approach as TASK-82 (fetch_wikidata_hebrew.py or an extension of it); GeoNames Hebrew names and overrides keep priority; count of counties gaining a Hebrew name recorded
- [x] #2 US counties whose Hebrew name would read as a city get the word מחוז, through a checked-in county override file or a rule, with Los Angeles County and Kern County covered; city-level units like Derby or Liverpool stay as they are
- [x] #3 Hebrew picker rows that show a county read naturally (checked on the emulator for Brentwood CA and at least one other pair); the README rebuild guide covers the new step and file; generator and Kotlin tests cover it; asset rebuilds byte-identically; size change recorded
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Generator: build_city_data.py gets county Hebrew names in priority county_overrides.tsv (new, keyed country.admin1.admin2) > GeoNames he > Wikidata label (new pinned snapshot wikidata_counties.tsv, P1566 = the county's admin2 GeoNames id, same wikidata_label() cleaning/Hebrew check), only for counties that counties.tsv bundles.
2. Rule: a US county (English name ends in 'County') whose Hebrew name lacks מחוז gets 'מחוז ' prefixed (Los Angeles County, Kern County); other countries' units (Derby, Liverpool, Shenzhen, Toluca) untouched. Hand fixes in county_overrides.tsv.
3. fetch_wikidata_hebrew.py --counties writes the county snapshot (ids worked out as the build does); fetch once, check every added name by hand, record counts.
4. Tests: generator unit tests + fixture snapshot/expected output; Kotlin CityRepositoryTest for Brentwood's Hebrew county. README step 8 / inputs / refresh updated. Rebuild asset twice (byte-identical), record sizes.
5. Gate build + Roborazzi; emulator check in Hebrew (Brentwood CA + another pair), evidence under /Users/daniel/.paseo/evidence/task-83/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16: promoted from DRAFT-56; scope agreed: Wikidata Hebrew county names plus a few hand fixes. State on master after TASK-82: 23 of 596 bundled counties have a Hebrew name; Los Angeles County reads 'לוס אנגלס' and Kern County 'קרן' (look like cities); the other 573 show in English inside Hebrew rows (e.g. 'Delaware County, פנסילבניה, ארצות הברית'). City-level admin2 units such as Derby, Liverpool, Shenzhen and Toluca are correct as they are.

Task agent, 2026-12-16: implemented and verified at commit 31f92c7 (code/asset); this notes commit follows it.

Implementation: build_city_data.county_hebrew(): county_overrides.tsv (new, key country.admin1.admin2) > GeoNames he > Wikidata label from the new pinned snapshot scripts/geonames/wikidata_counties.tsv (P1566 = the county's admin2 GeoNames id, same wikidata_label() cleaning and Hebrew-letters check). Rule: a US county whose English name ends in 'County' and whose Hebrew name doesn't start with מחוז gets 'מחוז ' (Kern County: קרן -> מחוז קרן); other countries untouched (Derby, Liverpool, Shenzhen, Toluca stay). counties_to_show() now returns county keys; build() returns the bundled counties without GeoNames/override Hebrew, which fetch_wikidata_hebrew.py --counties asks for (one query, generic User-Agent). Snapshot limited to bundled counties; the build stops on a snapshot id or override key that is not a bundled county.

Counts (2026-12-16 download): 478 bundled counties (603 places). Hebrew: 23 before -> 150 after (123 Wikidata, 4 overrides for counties without one, LA County respelled by override, Kern via the rule). Every one of the 127 added/changed names was checked by hand: 3 wrong Wikidata labels (Rajkot = the city's item; Camarines Sur 'איי קמרינס'; Anne Arundel typo 'ארנדנל') and Bhavnagar district lacking מחוז are fixed in county_overrides.tsv (5 lines incl. מחוז לוס אנג׳לס). Snapshot re-fetched after the overrides: 451 ids asked, 123 labels. 328 counties stay English (12 of them US).

Tests: cd scripts/geonames && python3 -m unittest test_build_city_data: OK (new test_county_hebrew_names, test_county_tables_are_checked; fixture county snapshot/overrides; expected counties.tsv updated). Kotlin: CityRepositoryTest Brentwood Hebrew counties updated, new countiesReadAsCountiesInHebrew (Alta Sierra: מחוז קרן / מחוז נבאדה). Gate ./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug: BUILD SUCCESSFUL (log /tmp/task83/gate.log).

Reproducible: two rebuilds byte-identical (shasum of all six asset files equal). Size: counties.tsv 14,243 -> 17,735 bytes (gzip -9: 6,263 -> 7,365, about +1.1 KB in the APK); no other asset changed.

Emulator (Levana_Agent_Template_API_36_1, app locale he, debug build of 31f92c7), city picker: Brentwood -> 'מחוז קונטרה קוסטה, קליפורניה, ארצות הברית' and 'מחוז לוס אנג׳לס, קליפורניה, ארצות הברית'; Alta Sierra -> 'מחוז קרן, ...' and 'מחוז נבאדה, ...'; Woodbury NY -> 'מחוז אורנג׳, ניו יורק, ...' and 'מחוז נסאו, ניו יורק, ...'. Evidence: /Users/daniel/.paseo/evidence/task-83/01-he-brentwood.png|xml, 02-he-alta-sierra.png|xml, 03-he-woodbury.png|xml.

README: inputs (county_overrides.tsv, wikidata_counties.tsv), step 8 rule and counts, step 10 output line, refresh order (fetch --counties after the place snapshot and build), tests, checks. THIRD_PARTY_NOTICES.md text and its generator name the new files. Handover: backlog/handover/TASK-83.md (notices dependency drift on master; remaining English counties). No store-listing impact (city picker county rows only).

Coordinator, merge 2026-12-16: reviewed overrides and rule. Handover: the counties-in-English draft filed as DRAFT-59 (the id of the draft promoted to TASK-84 was reused by the CLI); the THIRD_PARTY_NOTICES finding duplicates DRAFT-57 and was not filed.

CI run 49839782559 passed on 4f671b81 (master).
<!-- SECTION:NOTES:END -->
