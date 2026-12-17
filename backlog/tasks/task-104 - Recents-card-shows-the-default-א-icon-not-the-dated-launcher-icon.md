---
id: TASK-104
title: Recents card shows the default א icon, not the dated launcher icon
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T00:58:03Z'
updated_date: '2026-12-17T12:04:10Z'
labels:
  - launcher
  - polish
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Seen while verifying TASK-102 on the emulator (API 36.1, Pixel Launcher). The Levana card in Recents shows the application icon (`@mipmap/ic_launcher`, the א fallback) even when a dated alias such as MainActivityDay09 is the enabled launcher entry. The card belongs to MainActivity's task, which takes its icon from the application, not from the alias that launched it.

Evidence: /Users/daniel/.paseo/evidence/task-102/after-alias-warm-recents-2.png (launcher alias MainActivityDay07, card header icon א).

Proposal: decide whether this matters. If it does, the app could call `Activity.setTaskDescription` with the current day's icon on resume. Purely cosmetic and present before TASK-102.
<!-- SECTION:DESCRIPTION:END -->
