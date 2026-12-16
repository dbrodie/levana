---
id: TASK-92
title: 'Event editor: Save can crash the app or save twice'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T20:05:25Z'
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
- [x] #1 Two Save intents in a row insert one event
- [x] #2 A repository that throws shows a localized error, no crash, and Save works again
- [x] #3 Process death right after a save does not insert a second copy; gate passes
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

Implemented on branch task-92-event-editor-save. Tested commit bed447c0.

Changes (smallest fix; no new types or phase field, which would have been the bigger change)
- AddEditEventViewModel.save(): ignored while isSaving or saved; insert/update in try/catch (CancellationException rethrown). A failure sets isSaving=false, saveFailed=true and keeps the input; the next Save clears it.
- AddEditEventState: errorMessage: String? (never set) replaced by saveFailed: Boolean.
- Draft gains saved (defaults false, so older drafts still restore). A draft restored saved makes the screen close at once (existing LaunchedEffect on saved), and Save is ignored.
- AddEditEventScreen: localized error text above Save when saveFailed (as ContactBirthdayScreen does). New string event_save_failed (en 'Could not save the event. Please try again.', iw 'לא ניתן לשמור את האירוע. נסו שוב.').

Reproduced before the fix (new tests run against the unfixed save(), with only saveFailed added to the state): all three failed: two inserts for two Save intents; the failure not surfaced; the restored draft not saved (3 of 39 failed, /Users/daniel/.paseo/evidence/task-92/repro-before-fix-results.xml).

Tests (AddEditEventViewModelTest): twoSaveIntentsInARowInsertOneEvent; aFailedSaveIsShownWithoutExceptionTextAndSaveWorksAgain (new and edited event, state never holds the exception text, nothing written, retry saves); aProcessKilledRightAfterASaveDoesNotSaveAgain.
Gate: ./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug → BUILD SUCCESSFUL on bed447c0, 1133 tests, 0 failures (gradle-full.log).

Emulator (own headless Levana_Agent_Template_API_36_1, debug build of bed447c0), evidence /Users/daniel/.paseo/evidence/task-92/:
- New event 'DoubleTap', Save tapped three times concurrently (parallel adb input taps) → editor closed, My events and the database (pulled, db-after.txt) hold one row (01-03).
- Edited it to 'DoubleTapEdited', Update tapped three times → one row, updated (04, 05). No FATAL EXCEPTION in logcat.txt.
Limitations: a database failure and process death right after Save cannot be triggered on the device, so the error text and the saved-draft path are covered by unit tests only; the error text has no Roborazzi screenshot (the editor has no screenshot tests). The pre-fix build was not run on the emulator, so the device double-tap check shows the fixed behaviour, not the original bug. No store-listing impact. No handover findings.

CI run 49891281588 passed on master (c0c37b51d85f5035c10b8795f81e2797833c3a4e).
<!-- SECTION:NOTES:END -->
