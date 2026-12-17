---
id: TASK-57.4.3
title: Multi-day events and holidays marked as day n of m everywhere (A6)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:50Z'
updated_date: '2026-12-17T15:23:47Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 117000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 A6 (owner 2026-12-17): two identical 'Rosh Chodesh Kislev' cards on consecutive days look like a duplicate. The owner wants every multi-day occurrence marked so consecutive days are distinguishable: two-day Rosh Chodesh, multi-day Yom Tov / Chol Hamoed / Chanukah, and multi-day personal or device-calendar events. The day sheet already shows 'Day n of m' for Yom Tov (TASK-57.2).
First verify where this is missing (Agenda, day sheet, month chips, widgets, notifications), then apply one consistent pattern, e.g. 'Rosh Chodesh Kislev · day 1 of 2'. Month-grid chips may stay short if space doesn't allow.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 An inventory of where multi-day items appear and whether they show which day they are, recorded in the notes
- [ ] #2 Agenda and day sheet mark day n of m for multi-day holidays (incl. two-day Rosh Chodesh) and multi-day events, EN+HE
- [ ] #3 Unit tests for the day n of m computation (incl. year boundaries)
- [ ] #4 Screenshots re-recorded; Figma updated to match
<!-- AC:END -->
