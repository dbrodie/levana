---
id: DRAFT-25
title: Agenda tinted holiday cards still use a 16% alpha fill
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
Found in TASK-57.19's alpha sweep. `AgendaScreen.kt:635` builds the TINTED card fill as `tint.copy(alpha = 0.16f).compositeOver(surface)`. It is a fill, not text, so it does not break TASK-57.19's criterion, but it is the last hand-made tint left now that chips use container roles. Figma keeps the `tint/*-16` variables only for these cards (the 18% chip tints were removed in TASK-57.19).
Proposal: use the category's `*Container` role for tinted agenda cards, and remove the `tint/*-16` Figma variables if nothing else uses them.
<!-- SECTION:DESCRIPTION:END -->
