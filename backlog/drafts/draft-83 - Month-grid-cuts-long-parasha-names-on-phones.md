---
id: DRAFT-83
title: Month grid cuts long parasha names on phones
status: Draft
assignee: []
created_date: '2026-12-23T19:05:36Z'
labels:
  - calendar
  - month-grid
  - design-review
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.20, while drawing the walkthrough's sample month with the real `DayCell` at phone width. A parasha chip on a 360–393dp phone shows about six characters at 9sp bold, so "Chayei Sarah" is "Chayei…", and "Lech Lecha" and other two-word names are cut too (English; the Hebrew names mostly fit). The day sheet shows the full name. The walkthrough now shows a single week (Vayera, which fits) to avoid it. Proposal: decide with the owner whether the grid should use a short form of long parasha names (as printed luachs do), let the chip wrap to two lines when the cell has room, or keep the ellipsis.
<!-- SECTION:DESCRIPTION:END -->
