---
id: TASK-92
title: 'Event editor: Save can crash the app or save twice'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T19:36:24Z'
labels:
  - state-machine
  - events
  - bug
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: event editor (review §4 M19).

Problem: the phase is spread over `isLoading`, `isSaving`, `saved` and an `errorMessage` that nothing ever sets (`ui/events/AddEditEventState.kt:11,32-34`).
- `save()` runs `repository.insert/update` without a `try` (`ui/events/AddEditEventViewModel.kt:285-307`). A database failure ends the app; if it were caught, `isSaving` would stay true.
- Only the button's `enabled` prevents a second Save (`ui/events/AddEditEventScreen.kt:201`); `save()` checks only the title (`:278`), so two taps in one frame insert a new event twice.
- The draft is still written after `saved` (`:80-83`). Process death between the insert and navigation restores a new-event draft, and saving it inserts a second copy (a tiny window).

Proposal: `phase: Loading | Editing | Saving | Saved | Failed` replacing the four fields.
- Save is accepted only from `Editing`/`Failed`. It moves to `Saving`, then to `Saved` or `Failed`, which shows a localized message and never exception text, as TASK-79 does.
- The draft carries the phase, so a restored `Saved` navigates away instead of saving again.
- `yearChosen`, `prefilled` and `preservedDate` stay as they are (already in the draft).

Tests to add, in `ui/events/AddEditEventViewModelTest.kt`: two Save intents → one insert; a repository that throws → `Failed`, no crash, Save possible again; process death after `Saved` → no second insert.

Review: specs/reviews/2026-12-16-state-machines.md §4 M19.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Two Save intents in a row insert one event
- [ ] #2 A repository that throws shows a localized error, no crash, and Save works again
- [ ] #3 Process death right after a save does not insert a second copy; gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Smallest fix, no new types:
1. Reproduce first: VM tests for double Save (two inserts), a throwing repository (exception escapes), and process death after Saved (draft restored, second insert).
2. AddEditEventViewModel.save(): ignore Save while isSaving or saved; wrap insert/update in try/catch (CancellationException rethrown) -> isSaving=false, saveFailed=true; a new Save clears it.
3. State: errorMessage: String? (never set) becomes saveFailed: Boolean; isLoading/isSaving/saved stay (a phase field is not the smaller change).
4. Draft gains saved (default false); a restored saved draft sets saved=true, so the screen navigates away and Save is ignored.
5. Screen: localized error text (event_save_failed, en + iw) above Save, like ContactBirthdayScreen.
6. Gate incl. verifyRoborazziDebug; emulator check (create, edit, double-tap Save); evidence /Users/daniel/.paseo/evidence/task-92/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope: fix the bugs with the smallest change: catch the save failure and show a localized message (as TASK-79 does), ignore Save while a save is in progress (in the view model, not only the button), and don't restore a draft of an event that was already saved. Replace isLoading/isSaving/saved/errorMessage with one phase field only if that is the smaller change.
<!-- SECTION:NOTES:END -->
