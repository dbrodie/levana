---
id: DRAFT-24
title: Zmanim widget past times are only subtly different from upcoming times
status: Draft
assignee: []
created_date: '2026-12-16T11:17:40Z'
labels:
  - ui
  - widget
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.19. Past times now use `onSurfaceVariant` (10.9:1 dark, 8.9:1 light) instead of `onSurface` at 50% (which failed contrast). The old code comment warned that this makes past vs upcoming harder to see; on the emulator the difference is visible but subtle.
Evidence: `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/dark_home_p2.png`, `light_home_widgets_p1.png`.
Proposal: add a non-colour cue for past rows (e.g. a smaller/regular weight time, a divider before the next zman, or hide rows older than the previous zman).
<!-- SECTION:DESCRIPTION:END -->
