---
id: TASK-91
title: Date picker mode as one field (grid, year list, typed input)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:58Z'
updated_date: '2026-12-16T19:22:39Z'
labels:
  - state-machine
  - ui
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: date picker reducer (review §3 X1).

Problem: the picker's mode is two fields, `yearListOpen: Boolean` and `input: DateInputState?` (`ui/datepicker/DatePickerState.kt:21-23`). `ToggleYearList` while typed input is open produces `yearListOpen = true` with `input != null` (`DatePickerReducer.kt:61`). It is unreachable only because the UI hides the year button in input mode.

Proposal: `mode: PickerMode` with `Grid`, `YearList` and `Input(DateInputState)`. The reducer's existing transitions map one-to-one; `ToggleYearList` is ignored in `Input`. No visible change.

Tests to add, in `ui/datepicker/DatePickerReducerTest.kt`: `ToggleYearList` in input mode is a no-op; every existing test passes unchanged. `screenshots/DatePickerScreenshotTest.kt` stays identical.

Review: specs/reviews/2026-12-16-state-machines.md §3 X1.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The picker state has one mode field; ToggleYearList in typed input is a no-op
- [ ] #2 Existing reducer tests pass; date picker screenshots unchanged; gate passes
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope as in the Proposal: replace yearListOpen + input with one mode; no visible change.
<!-- SECTION:NOTES:END -->
