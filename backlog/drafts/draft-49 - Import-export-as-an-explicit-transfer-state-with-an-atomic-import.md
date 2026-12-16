---
id: DRAFT-49
title: Import/export as an explicit transfer state with an atomic import
status: Draft
assignee: []
created_date: '2026-12-16T13:25:58Z'
labels:
  - state-machine
  - events
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: events import/export (review §4 M18). Subsumes draft-39.

Problem: only the outcome is state (`importResult`, `message`); there is no busy state (`ui/events/EventsViewModel.kt:181-249`). The menu stays enabled while an import runs. A second import dedupes against a snapshot taken before the first one's inserts (`:234-241`) and can insert duplicates. Inserts are one at a time, outside a transaction, with no catch, so a failure mid-way ends the app and leaves a partial import (draft-39).

Proposal: `transfer: Idle | Importing | Exporting` in `EventsState`; import/export menu items are disabled while busy. Insert the import plan in one Room transaction (`PersonalEventDao.insertAll` under `@Transaction`). On failure show "Import failed. Nothing was imported." (no exception text) and leave the database unchanged. Existing results and messages stay as they are.

Tests to add, in `ui/events/EventsFileIoTest.kt`: two imports in a row (the second waits or is refused, with no duplicates); a DAO that throws mid-insert → nothing imported, message shown, no crash; the busy state while a slow read runs.

Review: specs/reviews/2026-12-16-state-machines.md §4 M18.
<!-- SECTION:DESCRIPTION:END -->
