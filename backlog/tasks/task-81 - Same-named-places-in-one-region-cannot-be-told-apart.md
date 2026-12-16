---
id: TASK-81
title: Same-named places in one region cannot be told apart
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T12:14:58Z'
updated_date: '2026-12-16T13:14:25Z'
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
