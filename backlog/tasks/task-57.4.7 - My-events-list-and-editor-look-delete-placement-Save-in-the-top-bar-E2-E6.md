---
id: TASK-57.4.7
title: >-
  My events list and editor: look, delete placement, Save in the top bar (E2,
  E6)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:52Z'
updated_date: '2026-12-17T19:57:13Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 121000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 E2 + E6 (owner 2026-12-17).
- E2: every My events row has a delete icon; with it gone the list would be bare names. Design a list that looks good (e.g. secondary line with date/kind) and choose where delete lives based on what looks good — likely in the editor's top bar.
- E6: move Save from the full-width bottom button to the editor's top app bar; when Save is disabled, show why (hint under Title).
Figma task page and owner acceptance first, then implement.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Design accepted by the owner on a Figma task page
- [ ] #2 Events list rows look complete without a delete icon on each row (or per the accepted design)
- [ ] #3 Editor has Save (and delete for existing events) in the top bar; disabled Save explains why
- [ ] #4 Delete still asks for confirmation
- [ ] #5 Screenshots re-recorded; Figma updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Phase 1 — design (Figma task page "TASK-57.4.7 — My events list and editor: delete placement, Save in the top bar (E2, E6)", node 199:29279). Three options, each with the Events list, Add event (title blank, Save disabled + hint) and Edit event, EN + HE light. Screenshots: /Users/daniel/.paseo/evidence/task-57.4.7/design/option-{A,B,C}.png.
- Option A: current cards without Delete; lines = name / Hebrew date / kind (yahrzeit only) + "Next: <date>" (next occurrence, already computed for Show in calendar). Editor top bar: back, title, Delete icon (existing events only), filled Save. Delete opens the existing confirmation dialog.
- Option B: cards with a Hebrew date tile (day + month), name, kind + next date. Editor top bar: text Save + overflow menu holding Delete (existing events only).
- Option C: one grouped list (dividers, no per-row cards), 40dp kind avatar, overline kind, name, Hebrew date · next date. Editor: filled Save in the top bar; "Delete event" outlined (error) button at the end of the form.
- All options: the full-width bottom Save/Update button goes; Save is disabled while the title is blank and the Title field shows "Enter a title to save" as supporting text. Show in calendar stays on each row. Tap a row = edit (unchanged).
Phase 2 (after owner acceptance): Save/Delete actions registered into LevanaTopBar from AddEditEventScreen via the existing onRegisterTopBarActions slot (NavHost passes it); keep TASK-92 save guard (isSaving/saved) and saveFailed message; delete via a new AddEditEventIntent + repository delete in the view model, confirmation dialog in the editor; remove the row Delete from EventCard. Pure function for Save-enabled / hint state with unit tests. Re-record Roborazzi baselines, emulator check (EN + HE), move accepted frames into production Figma.
<!-- SECTION:PLAN:END -->
