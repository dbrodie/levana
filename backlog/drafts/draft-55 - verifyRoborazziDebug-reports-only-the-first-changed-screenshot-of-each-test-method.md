---
id: DRAFT-55
title: >-
  verifyRoborazziDebug reports only the first changed screenshot of each test
  method
status: Draft
assignee: []
created_date: '2026-12-21T19:46:16Z'
labels:
  - testing
  - screenshots
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
In TASK-125.2 verify failed 34 baselines, but recording changed 57: the other 23 (e.g. `app_agenda_gregorian_*`, `listdetail_*_collapsed_*`, `*_list_50_*`, `*_list_65_*`) are later captures in the same test methods, which stop at the first mismatch, so verify never compared them. A verify run therefore understates what changed, and a regression in a later capture is hidden behind an expected change in an earlier one. Proposal: compare all captures of a method before failing (Roborazzi's `RoborazziOptions.compareOptions` / collect-then-assert), or split the parameterised captures into separate test cases.
<!-- SECTION:DESCRIPTION:END -->
