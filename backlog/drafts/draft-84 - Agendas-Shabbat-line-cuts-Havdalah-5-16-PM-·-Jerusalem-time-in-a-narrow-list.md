---
id: DRAFT-84
title: >-
  Agenda's Shabbat line cuts "Havdalah 5:16 PM · Jerusalem time" in a narrow
  list
status: Draft
assignee: []
created_date: '2026-12-23T19:05:36Z'
labels:
  - agenda
  - ui
  - large-screen
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.20. TASK-57.20 lets the Agenda's candle-lighting basis wrap to two lines instead of being cut ("40 min before sun…" on a 360dp phone and in the two-pane list at 40%). The Shabbat card's secondary line, havdalah with the city's clock, still has one line and is cut in the same narrow list: `app/src/test/screenshots/listdetail_agenda_fold8_ultra_inner_portrait_list_40_en_light.png` shows "Havdalah 5:16 PM · Jerusale…". Proposal: give the Shabbat card's secondary line two lines as well (`CardContent.secondaryMaxLines`), or put the city's clock on its own line as candle lighting does (TASK-125.3).
<!-- SECTION:DESCRIPTION:END -->
