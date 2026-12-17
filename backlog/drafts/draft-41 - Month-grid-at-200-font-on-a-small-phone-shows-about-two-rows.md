---
id: DRAFT-41
title: Month grid at 200% font on a small phone shows about two rows
status: Draft
assignee: []
created_date: '2026-12-17T19:49:40Z'
labels:
  - design-review
  - accessibility
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.4.8. At system font scale 2.0 on a 360x640dp window, the grid floor (ScrollingGrid: 320dp x font scale = 640dp) and the larger peek (~285dp) leave about 2 week rows visible above the collapsed day sheet, for any month. The header title also truncates ("January …") and the subtitle shows only "Te". Cell text is already capped at 1.3, so the floor scaling by the uncapped font scale makes cells about 100dp tall for text that is capped. Evidence: /Users/daniel/.paseo/evidence/task-57.4.8/robolectric/six_row_gregorian_small_x2.0_en_light.png. Proposal: scale the floor by the capped scale (CellMaxFontScale), and/or cap the peek's font-scale growth on short windows.
<!-- SECTION:DESCRIPTION:END -->
