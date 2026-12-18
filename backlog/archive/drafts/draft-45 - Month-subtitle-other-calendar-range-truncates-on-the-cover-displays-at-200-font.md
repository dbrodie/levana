---
id: DRAFT-45
title: >-
  Month subtitle (other-calendar range) truncates on the cover displays at 200%
  font
status: Draft
assignee: []
created_date: '2026-12-18T05:22:34Z'
labels:
  - foldable
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
At 200% font on the Fold8 cover the subtitle beside the Hebrew|Gregorian selector reads "Cheshvan–Ki" (`foldable_font200_calendar_fold8_cover_en_light.png`), and on the Ultra cover it reads "Cheshv" (`foldable_font200_calendar_fold8_ultra_cover_en_light.png`). This predates TASK-112: the subtitle row was not changed. Proposal: let the subtitle wrap to two lines, or move the selector below it when the subtitle doesn't fit. Originating task: TASK-112 (seen while reviewing its baselines).
<!-- SECTION:DESCRIPTION:END -->
