---
id: TASK-108
title: An import that fails while saving events crashes the app
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T12:31:31Z'
updated_date: '2026-12-17T14:53:12Z'
labels:
  - bug
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-79 by code reading; not reproduced. `EventsViewModel.importEvents` catches parse and validation failures, but the loop that inserts the parsed events (`personalEventRepository.insert`) runs in `viewModelScope` without a catch. A database failure mid-import (disk full, a locked or corrupted database) would end the app, and the events inserted before the failure stay, so the user cannot tell what was imported.

Proposal: insert the plan in one Room transaction; on failure show a localized "Import failed. Nothing was imported." (no exception text, as TASK-79) and keep the database unchanged. Cover it with a view-model test using a DAO that throws on insert.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A database failure while saving imported events does not crash the app
- [ ] #2 The import is all-or-nothing: on a save failure no imported event stays in the database (one Room transaction), and existing events are unchanged
- [ ] #3 On a save failure the import dialog shows a localized 'Import failed' message saying nothing was imported (EN + HE), with no exception text
- [ ] #4 A successful import still imports every new event and reports imported/skipped counts as before
- [ ] #5 Unit tests cover a save failure partway through (real in-memory Room DB: rolled back, error state) and the happy path
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. PersonalEventDao: @Transaction default insertAll(events) looping insert, so Room runs it in one transaction (fakes inherit the loop).
2. PersonalEventRepository.insertAll delegates to it.
3. EventsViewModel.importEvents: insertAll in try/catch (rethrow CancellationException); on failure set ImportResult(saveFailed = true) like invalidFile; also guard getAllOnce in the same catch.
4. ImportResult.saveFailed; EventsScreen dialog: 'Import failed' title + new events_import_save_failed text (EN+HE).
5. Tests in EventsFileIoTest: real in-memory Room DB with a trigger that aborts one insert → saveFailed, DB keeps only its prior events; happy path with real DB imports all; fake DAO that throws partway → no crash, saveFailed.
6. Gate + verifyRoborazziDebug; emulator check of a normal import.
<!-- SECTION:PLAN:END -->
