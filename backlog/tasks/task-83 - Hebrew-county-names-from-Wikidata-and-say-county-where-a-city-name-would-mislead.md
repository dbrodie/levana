---
id: TASK-83
title: >-
  Hebrew county names: from Wikidata, and say 'county' where a city name would
  mislead
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T14:55:23Z'
updated_date: '2026-12-16T15:44:51Z'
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
- [ ] #1 County (admin2) Hebrew names come from Wikidata (by GeoNames id, P1566) through the same pinned-snapshot approach as TASK-82 (fetch_wikidata_hebrew.py or an extension of it); GeoNames Hebrew names and overrides keep priority; count of counties gaining a Hebrew name recorded
- [ ] #2 US counties whose Hebrew name would read as a city get the word מחוז, through a checked-in county override file or a rule, with Los Angeles County and Kern County covered; city-level units like Derby or Liverpool stay as they are
- [ ] #3 Hebrew picker rows that show a county read naturally (checked on the emulator for Brentwood CA and at least one other pair); the README rebuild guide covers the new step and file; generator and Kotlin tests cover it; asset rebuilds byte-identically; size change recorded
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
<!-- SECTION:NOTES:END -->
