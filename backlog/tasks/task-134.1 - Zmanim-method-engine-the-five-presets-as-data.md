---
id: TASK-134.1
title: 'Zmanim method engine: the five presets as data'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-28T14:13:19Z'
updated_date: '2026-12-28T14:13:28Z'
field_updated_at:
  status: '2026-12-28T14:13:28.033Z'
  assignee: '2026-12-28T14:13:28.033Z'
labels:
  - zmanim
  - halacha
dependencies: []
parent_task_id: TASK-134
ordinal: 161000
workflow_history:
  - at: '2026-12-28T14:13:19Z'
    status: To Do
  - at: '2026-12-28T14:13:28Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Move the five built-in zmanim methods (ZmanimMethodCalendar's per-method when branches) onto a per-row formula engine, as designed in TASK-134's notes (direction B). No visible change: every time, every line, its keys, the details-page texts, reminders, widgets, fasts and Shabbat ends stay identical. The engine and its data model are what TASK-134.2's Custom method builds on, so the formula vocabulary must cover a user-editable custom method too (serialisable to DataStore).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A method is a data definition (fixed row set, each row a formula from the TASK-134 vocabulary); the five presets are five definitions; ZmanimMethodCalendar's public surface used by the app is unchanged
- [ ] #2 Tests prove identical times for every row and event time of all five presets against the pre-refactor code, over many dates (incl. polar, DST, Erev Pesach, fasts) and places (Jerusalem, Tiberias, Tel Aviv, New York, London, a far-north city, southern hemisphere); ZmanimMethodSourcesTest still passes
- [ ] #3 Details-page rule texts for the presets unchanged; Roborazzi baselines unchanged; the gate passes
- [ ] #4 A definition round-trips through a serialised form (for Custom), with a test
<!-- AC:END -->
