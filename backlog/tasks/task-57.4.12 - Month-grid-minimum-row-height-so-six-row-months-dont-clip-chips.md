---
id: TASK-57.4.12
title: 'Month grid: minimum row height so six-row months don''t clip chips'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T20:01:38Z'
updated_date: '2026-12-17T20:01:39Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 127000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4.8 (C9). Owner decision 2026-12-17: option 2, minimum row height with the grid scrolling. On a 360×640dp phone six-row months give ~50dp rows and clip the second chip (Hebrew mode in Hebrew shows only a sliver); with TASK-57.4.10's Havdalah chip most Shabbats have two chips. Set the grid's minimum height from the number of rows (~58dp per row, enough for the day number and two chips at the current chip size) instead of the fixed 320dp; when the space is smaller, the grid scrolls (make it discoverable, e.g. the sixth row partly visible above the sheet). Normal phones must look unchanged. Evidence and renders: /Users/daniel/.paseo/evidence/task-57.4.8/ (incl. SixRowMonthScreenshotTest.kt). Also consider the side finding that the minimum height scales with the full font size although cell text is capped at 1.3 (DRAFT-41) only if it's the same code; otherwise leave it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 On a 360×640dp phone, six-row months show both chips whole in every cell, EN+HE, Gregorian and Hebrew modes; the grid scrolls when needed
- [ ] #2 Five-row months and normal-size phones look unchanged (baselines)
- [ ] #3 A six-row small-phone screenshot test guards it
<!-- AC:END -->
