---
id: DRAFT-23
title: primaryContainer and secondaryContainer are nearly the same colour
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
Found in TASK-57.19. With the generated scheme, light `primaryContainer` `#D5E5F2` and `secondaryContainer` `#D8E4F1` (dark `#3A4954` vs `#3D4852`) are almost identical, because the core primary `#3B4A55` and secondary `#5A6570` share hue and chroma. So Rabbinic chips (Chanukah, secondary) look like parsha/candle chips (primary), and the drawer's selected city card looks like a primary surface.
Evidence: `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/light_month_collapsed.png`; values in `new-scheme.json`.
Proposal: give the secondary core colour a distinct hue or more chroma (owner decision on brand), or map Rabbinic chips to a different family.
<!-- SECTION:DESCRIPTION:END -->
