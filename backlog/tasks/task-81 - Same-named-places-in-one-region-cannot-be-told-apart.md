---
id: TASK-81
title: Same-named places in one region cannot be told apart
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T12:14:58Z'
updated_date: '2026-12-16T13:16:02Z'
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
- [ ] #1 When two search results would show the same name and 'Region, Country', those rows (only those) also show the county (GeoNames admin2), so the Pennsylvania Springfields read differently; other rows are unchanged
- [ ] #2 The admin2 data comes from the checked-in reproducible data script; asset size change recorded; generator and search tests cover it
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Generator: pin admin2Codes.txt (same 2026-12-16 download dir; sources.sha256). Keep each place's GeoNames admin2 key; clear it for places relabelled to Israel (Judea and Samaria, Jerusalem lists, or IL places moved to IL.WE) since their county belongs to the old region. Group places by (shown name, country, admin1) in English and in Hebrew (Hebrew name, else English); for each group of 2+ whose county names differ, write the members' counties to a new small asset counties.tsv (id, English county, Hebrew county or empty). English county = admin2Codes name (Israeli ones without romanization marks, like place names); Hebrew = best GeoNames 'he' alternate of the admin2 id. places.txt format unchanged.
2. Kotlin: parse counties.tsv in CityRepository (lazy, small); search() gives each result a 'place' line; results whose name + 'Region, Country' equal another result's get 'County, Region, Country' (Hebrew county, else Latin, in the Hebrew UI). CityPickerViewModel uses it. Other rows unchanged.
3. Tests: Python fixture rows for a colliding pair (+ a unique name and an Israeli case) and expected output; Kotlin: Pennsylvania Springfields read differently in English and Hebrew, a unique name/other rows unchanged; ViewModel row.
4. Regenerate asset, README, record asset/APK size; gate incl. verifyRoborazziDebug; Python tests; emulator Springfield search en/he; evidence in /Users/daniel/.paseo/evidence/task-81/.
<!-- SECTION:PLAN:END -->
