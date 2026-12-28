---
id: TASK-134.2
title: 'Custom zmanim method: copy a preset and edit its rows'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-28T14:13:19Z'
updated_date: '2026-12-28T14:17:29Z'
field_updated_at:
  status: '2026-12-28T14:13:28.332Z'
  assignee: '2026-12-28T14:13:28.332Z'
  content: '2026-12-28T14:17:29.060Z'
labels:
  - zmanim
  - halacha
  - settings
  - store-listing
dependencies:
  - TASK-134.1
parent_task_id: TASK-134
ordinal: 162000
workflow_history:
  - at: '2026-12-28T14:13:20Z'
    status: To Do
  - at: '2026-12-28T14:13:28Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The Custom method from TASK-134's notes, on the engine from TASK-134.1. Custom starts as a copy of one preset; the user edits each row's formula (kind, number, before/after) from a fixed row set; Magen Avraham day setting plus a per-time checkbox 'Also show the Magen Avraham time' on Shema, tefillah, mincha gedolah, mincha ketanah and plag. No generated rule text; the details page shows 'Custom, based on <preset>' and each row's formula in short form. No coherence enforcement. Store listing: a new Settings screen (the zmanim method chooser gains Custom).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Settings > Zmanim method offers Custom; choosing it asks which preset to start from and opens the Custom screen
- [ ] #2 The Custom screen lists the fixed rows with their formulas; each row's editor sets kind, number and before/after; rows can be turned off; MGA day setting and per-time MGA checkboxes as designed
- [ ] #3 The custom method is saved (survives restart), drives the day panel, widgets, reminders, fasts and Shabbat ends, and the details page shows it
- [ ] #4 Owner approved the screens from renders (EN/HE, light/dark, 200%) before final implementation; baselines and the gate pass
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Phase 1 (design only, no engine code; TASK-134.1 in parallel):
1. Write stateless design-mock composables with fake EN/HE data in the test source set (uncommitted): chooser dialog with Custom, 'start from which preset' dialog, Custom screen (two layouts: flat Settings list vs grouped cards), row editor (bottom sheet vs full-screen page; kinds: sun degrees / fixed minutes / seasonal minutes / seasonal hours into a day / same as another row ± minutes; number; before sunrise/after sunset; basis sea level/city height; a live 'today' preview), Magen Avraham day setting, per-time 'Also show the Magen Avraham time' checkboxes, and the Custom details page ('Custom, based on <preset>', formulas in short form).
2. Render with a Roborazzi JVM test to /tmp/task-134.2/renders (EN light, HE dark at 393dp; 200% for the Custom screen and editor), write a README index, compare against specs/DESIGN.md.
3. Message the coordinator with paths and owner questions; wait for approval.
Phase 2 (after approval and TASK-134.1 merged): build on 134.1's data model: Custom storage (DataStore), ViewModel/Intent/State, navigation route, strings EN/HE, details page, baselines, gate.
<!-- SECTION:PLAN:END -->
