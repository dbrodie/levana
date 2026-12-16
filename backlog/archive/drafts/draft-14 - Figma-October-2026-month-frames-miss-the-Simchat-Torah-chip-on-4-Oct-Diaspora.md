---
id: DRAFT-14
title: >-
  Figma: October 2026 month frames miss the Simchat Torah chip on 4 Oct
  (Diaspora)
status: Draft
assignee: []
created_date: '2026-12-16T07:08:34Z'
labels:
  - design-review
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.36. Several frames in the Levana Figma file (E1IFrxKcldXbXnvXy5Nzhd) show the October 2026 month grid, in the foreground or behind a sheet or the drawer. In all of them, 4 Oct (23 Tishrei) is a plain day with no holiday bar. The app defaults to Israel / Diaspora = Auto, which gives the Diaspora calendar on any device outside Israel's time zone (resolveIsInIsrael in device/DeviceContext.kt). In the Diaspora that day is Simchat Torah: TORAH category, chip tone Primary, the same as Shemini Atzeret on 3 Oct. TASK-57.36 fixed only the date picker frames (28:1752 and 37:786, now named "Diaspora") and the calendar shown behind their dialogs.

The Day 4 instances still showing no bar (Day cell, "Show bar 1" = false):
- Light: 128:4171 (Calendar / Month — Gregorian, sheet collapsed), 117:7294, 28:1526, 116:7005, 101:16000, 117:7667, 117:8021, 117:8422, 117:8800, 118:8632
- Dark: 128:4482, 120:15823, 37:331, 101:16356, 120:15744, 120:16145, 120:16476
- Hebrew (RTL): 44:100, 120:20439, 44:1304, 120:20057, 101:16718, 122:3475

Proposal: for each one, set "Show bar 1" = true and Label = "Simchat Torah" (the Hebrew frames use the Hebrew label "שמחת תורה"). If the row height or the bars change the layout, check it. Alternatively, state once on each Screens page that the frames show the Diaspora calendar. This needs the owner's choice of location, which should be the same as the TASK-57.36 decision (Diaspora). Before/after evidence for the picker fix: /Users/daniel/.paseo/evidence/task-57.36/.
<!-- SECTION:DESCRIPTION:END -->
