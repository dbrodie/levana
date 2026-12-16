---
id: DRAFT-46
title: >-
  Event editor — explicit phase and a safe Save (no failure path, no double-save
  guard)
status: Draft
assignee: []
created_date: '2026-12-16T13:25:57Z'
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
