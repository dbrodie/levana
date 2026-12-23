---
id: DRAFT-55
title: >-
  verifyRoborazziDebug reports only the first changed screenshot of each test
  method
status: Draft
assignee: []
created_date: '2026-12-21T19:46:16Z'
updated_date: '2026-12-21T21:37:49Z'
labels:
  - testing
  - screenshots
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
In TASK-125.2 verify failed 34 baselines, but recording changed 57: the other 23 (e.g. `app_agenda_gregorian_*`, `listdetail_*_collapsed_*`, `*_list_50_*`, `*_list_65_*`) are later captures in the same test methods, which stop at the first mismatch, so verify never compared them. A verify run therefore understates what changed, and a regression in a later capture is hidden behind an expected change in an earlier one. Proposal: compare all captures of a method before failing (Roborazzi's `RoborazziOptions.compareOptions` / collect-then-assert), or split the parameterised captures into separate test cases.
<!-- SECTION:DESCRIPTION:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Seen again in TASK-124 (2026-12-21): verify failed 66 images, recording changed 93 (27 hidden later captures, e.g. app_agenda_gregorian_*, app_day_sheet_shabbat_expanded_*, listdetail_*_list_50_*). Multi-capture methods: AgendaScreenshotTest.agenda, AppShellScreenshotTest.daySheetShabbat, ListDetailScreenshotTest, FoldableLargeTextScreenshotTest. A pixel-diff helper that lists differing regions per image: /tmp/TASK-124/tools/DiffBoxes.java. Proposal adds: or document the pitfall in AGENTS.md next to the Roborazzi step.
<!-- SECTION:NOTES:END -->
