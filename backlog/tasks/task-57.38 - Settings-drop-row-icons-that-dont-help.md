---
id: TASK-57.38
title: 'Settings: drop row icons that don''t help'
status: To Do
assignee: []
created_date: '2026-12-18T08:00:02Z'
labels:
  - design-review
  - ui
dependencies:
  - TASK-57.37
parent_task_id: TASK-57
ordinal: 132000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner (2026-12-18), while choosing icons for TASK-57.37: "Do we need icons for the settings? Why not have a separate task to remove unneeded icons from the settings."

Today almost every Settings row has a leading icon, and several are generic or repeated (for example the four yahrzeit rows all show the sunset icon). Material 3 lists treat leading icons as optional. Android's own Settings puts icons on top-level entries and usually none on rows inside a section.

Design first, on a Figma task page:
- show the current Settings and 2–3 options, for example: no row icons; icons only on rows that open another screen; icons only on section headers;
- the owner picks;
- implement through the TASK-57.37 icon map, removing map entries that are no longer used;
- apply the same choice to the sub-screens that use the Settings list style (Cities, Notifications, Developer, About) if it fits.

Runs after TASK-57.37, which touches the same code.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Owner picked a Settings icon approach on a Figma task page
- [ ] #2 Settings and its sub-screens follow it, in English and Hebrew, light and dark; unused icon-map entries removed
- [ ] #3 Baselines re-recorded; full gate passes; Figma updated
<!-- AC:END -->
