---
id: DRAFT-93
title: Custom method copied for one place kind keeps those formulas elsewhere
status: Draft
assignee: []
created_date: '2026-12-28T19:29:41Z'
labels:
  - zmanim
  - halacha
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
A Custom method is a preset resolved for the place kind (Jerusalem / elsewhere in Israel / abroad) of the city selected when it was made (`CustomMethod.copyOf`, `MethodDefinition.resolvedFor`), as decided for TASK-134.2. A user who makes it in Jerusalem from Eretz Yisrael – Ashkenaz and then travels abroad keeps Jerusalem's formulas (e.g. sunset from the city's height), while the preset would switch to its abroad branch. Proposal: decide whether Custom should keep the preset's `ByPlace` branches for rows the user hasn't changed (editor would then edit the branch for the current place), or say on the Custom screen which place kind it was copied for. Evidence: `CustomMethodEquivalenceTest` compares per place kind only. Originating task: TASK-134.2.

Originating task: TASK-134.2.
<!-- SECTION:DESCRIPTION:END -->
