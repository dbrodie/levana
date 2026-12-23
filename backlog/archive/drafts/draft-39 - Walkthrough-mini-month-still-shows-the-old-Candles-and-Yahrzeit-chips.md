---
id: DRAFT-39
title: Walkthrough mini-month still shows the old "Candles" and "Yahrzeit" chips
status: Draft
assignee: []
created_date: '2026-12-17T19:38:53Z'
labels:
  - walkthrough
  - design-review
  - store-listing
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.4.10 (emulator check, evidence `/Users/daniel/.paseo/evidence/task-57.4.10/emulator/01_launch.png`). The first walkthrough page draws its own mini month (`ui/walkthrough/WalkthroughIllustrations.kt`, not the real `DayCell`). It still shows a "Candles" chip on Friday and a generic "Yahrzeit" chip. Since TASK-57.4.10 the month grid shows the candle glyph with the candle-lighting time, the havdalah flame with its time on Shabbat, and event names. Proposal: make the illustration's chips follow the grid (reuse `DayChipView`, or draw the same glyph + time and an event name), so the walkthrough stays a faithful picture. Re-record the walkthrough baselines. The walkthrough is part of the store listing.
<!-- SECTION:DESCRIPTION:END -->
