---
id: DRAFT-89
title: >-
  dayinfo --render: select a day other than today, and render at a higher
  density
status: Draft
assignee: []
created_date: '2026-12-23T22:24:12Z'
labels:
  - tooling
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
For TASK-144's design comparisons I needed two things scripts/dayinfo --render can't do, so I patched `tools/DayInfoRender.kt` and `DayInfoRenderOptions.kt` temporarily (not committed): (1) render the month with another day selected (today without the selection outline), by clicking the day before; (2) render at xxhdpi instead of mdpi, so crops at 6x show the spacing between text and shapes. Proposal: add `--select DATE` (the selected day, default today) and `--density mdpi|xhdpi|xxhdpi` (default mdpi, so existing outputs are unchanged) to dayinfo --render, documented in docs/DEVELOPMENT.md "Day info". Originating task: TASK-144.
<!-- SECTION:DESCRIPTION:END -->
