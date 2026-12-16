---
id: DRAFT-22
title: Primary-family chips merge with the selected day cell
status: Draft
assignee: []
created_date: '2026-12-16T11:17:40Z'
labels:
  - design-review
  - ui
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.19. Chips now use `primaryContainer` / `onPrimaryContainer` (parsha, candles, Torah and Modern holidays). On the selected day the cell itself is `primaryContainer`, so those chips lose their outline and read as plain text (text contrast stays 7.2:1).
Evidence: `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/light_month_shabbat_selected.png`, `dark_month_shabbat_selected.png`.
Proposal: on the selected cell, draw primary chips on `surfaceContainerLowest`/`surface`, or use the inverse pair, so they keep a visible edge. Same decision needed in the Figma Day cell.
<!-- SECTION:DESCRIPTION:END -->
