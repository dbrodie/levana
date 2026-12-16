---
id: TASK-91
title: Date picker mode as one field (grid, year list, typed input)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:58Z'
updated_date: '2026-12-16T19:50:52Z'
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
- [x] #1 The picker state has one mode field; ToggleYearList in typed input is a no-op
- [x] #2 Existing reducer tests pass; date picker screenshots unchanged; gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. DatePickerState: replace yearListOpen + input with mode: PickerMode (sealed: Grid, YearList, Input(DateInputState)); keep input / yearListOpen as read-only derived getters so the dialog and existing tests read unchanged.
2. DatePickerReducer: map transitions one-to-one onto mode; ToggleYearList flips Grid<->YearList and is ignored in Input.
3. DatePickerReducerTest: add ToggleYearList-in-input no-op test; existing tests unchanged.
4. Gate incl. verifyRoborazziDebug (screenshots byte-identical); emulator check of grid, year list, typed input.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope as in the Proposal: replace yearListOpen + input with one mode; no visible change.

Agent, 2026-12-16 — tested commit abb2f7c7.
- Change: DatePickerState.yearListOpen + input replaced by mode: PickerMode (Grid, YearList, Input(DateInputState)), declared beside the state. yearListOpen and input stay as read-only derived getters, so the dialog and the existing tests read unchanged (the dialog got one local val for a smart cast). Reducer transitions map one-to-one; ToggleYearList returns the state unchanged in Input.
- Tests: new DatePickerReducerTest.theYearListToggleIsIgnoredDuringTypedInput; all existing reducer/view-model tests unchanged and passing (DatePickerReducerTest 28/28).
- Gate: ./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug — BUILD SUCCESSFUL; verifyRoborazziDebug passed and no screenshot file changed (date picker screenshots byte-identical). Log: /Users/daniel/.paseo/evidence/task-91/gate.log
- Emulator (Levana_Agent_Template_API_36_1, headless, debug build of abb2f7c7): Go to date → grid (01); month header → year list (02); pick 2030 → grid on Dec 2030 (03); Type a date → typed input, no year button (04); typed 03/15/1985 → selection Fri 15 Mar 1985 (05); switch to Hebrew → input stays, rewritten as 22 Adar 5745 (06); Choose on calendar → grid on Adar 5745 with the typed selection (07). No app exceptions in logcat (only an unrelated GoogleTTS native crash). Evidence: /Users/daniel/.paseo/evidence/task-91/
- Limitation: ToggleYearList during typed input cannot be triggered from the UI (no year button there); covered by the unit test only.

CI run 49888319192 passed on master.
<!-- SECTION:NOTES:END -->
