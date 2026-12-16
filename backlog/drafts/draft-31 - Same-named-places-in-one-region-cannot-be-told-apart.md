---
id: DRAFT-31
title: Same-named places in one region cannot be told apart
status: Draft
assignee: []
created_date: '2026-12-16T12:14:58Z'
labels:
  - city-picker
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Results show "Region, Country" to tell same-named places apart, but a few still read identically. For example, Pennsylvania has two Springfields (4561407, 7259029), both "Springfield / Pennsylvania, United States", so the user cannot tell which is which. Found in TASK-57.17; CityRepositoryTest asserts order rather than unique labels for this reason. (A similar Hebrew case, West Springfield, MA carrying GeoNames' Hebrew name "ספרינגפילד", was fixed in the override table.)

Proposal: when two results would show the same name and "Region, Country", add the county (GeoNames admin2, a small extra column) to those rows only.
<!-- SECTION:DESCRIPTION:END -->
