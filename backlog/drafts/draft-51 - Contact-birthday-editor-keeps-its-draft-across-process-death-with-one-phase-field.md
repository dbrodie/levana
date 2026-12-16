---
id: DRAFT-51
title: >-
  Contact-birthday editor keeps its draft across process death, with one phase
  field
status: Draft
assignee: []
created_date: '2026-12-16T13:25:58Z'
labels:
  - state-machine
  - events
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: contact-birthday editor (review §4 M20).

Problem: `ContactBirthdayViewModel` has no `SavedStateHandle`, so the picked contact and the chosen date are lost on process death. TASK-52.3 gave the event editor a draft; this editor was left out. Its seven flags (`isEditing`, `isSaving`, `saveComplete`, `error`, `contactsPermissionMissing`, `storedBirthdayUnchecked`, `storedBirthdayNotice`; `ui/birthday/ContactBirthdayState.kt:8-32`) allow combinations such as `saveComplete` with an `error`.

Proposal: a serialisable draft in `SavedStateHandle`, as in `AddEditEventViewModel` (contact key and name, date, mode, notice, preserved date). On restore, re-check the stored birthday before Save is enabled (`storedBirthdayUnchecked` semantics). Fold the flags into `phase: PickContact | CheckingStored | Editing(add|edit) | Saving | Saved`, with `permissionMissing` and `error` orthogonal.

Tests to add, in `ui/birthday/ContactBirthdayViewModelTest.kt`: input survives process death; a restored draft re-checks the stored birthday before Save; Saved is not saved again.

Review: specs/reviews/2026-12-16-state-machines.md §4 M20, §5.4.
<!-- SECTION:DESCRIPTION:END -->
