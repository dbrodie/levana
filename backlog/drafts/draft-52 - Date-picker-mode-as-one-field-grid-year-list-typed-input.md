---
id: DRAFT-52
title: Date picker mode as one field (grid, year list, typed input)
status: Draft
assignee: []
created_date: '2026-12-16T13:25:58Z'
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
