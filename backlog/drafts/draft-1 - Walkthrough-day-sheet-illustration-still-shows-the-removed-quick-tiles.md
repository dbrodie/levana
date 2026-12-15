---
id: DRAFT-1
title: Walkthrough day-sheet illustration still shows the removed quick tiles
status: Draft
assignee: []
created_date: '2026-12-15T21:41:56Z'
labels: []
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.2. The walkthrough's first page (WalkthroughIllustrations.kt, the TimeTile row using sheet_netz / sheet_shkia / sheet_candles around line 155) still draws the three quick tiles (Netz / Shkia / Candles) that TASK-57.2 removed from the day sheet. After TASK-57.2 the illustration no longer matches the app. Proposal: redraw it as the new sheet (Shabbat card with candle lighting + times card rows), and re-record the walkthrough baselines; walkthrough is a store-listing feature, so label store-listing. Evidence: first launch on the TASK-57.2 build shows the old tiles (/Users/daniel/.paseo/evidence/task-57.2/ once collected).
<!-- SECTION:DESCRIPTION:END -->
