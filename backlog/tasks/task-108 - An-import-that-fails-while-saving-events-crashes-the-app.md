---
id: TASK-108
title: An import that fails while saving events crashes the app
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T12:31:31Z'
updated_date: '2026-12-17T15:09:04Z'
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
- [x] #1 A database failure while saving imported events does not crash the app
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit 47e602c4 (code; this notes commit follows).

Change: PersonalEventDao.insertAll is a @Transaction default method (loops insert), so Room saves an import all-or-nothing; PersonalEventRepository.insertAll delegates. EventsViewModel.importEvents wraps the existing-events read and insertAll in one try/catch (CancellationException rethrown); on failure it sets ImportResult(saveFailed = true), and the import dialog shows 'Import failed' / events_import_save_failed: 'Could not save the events. Nothing was imported.' (HE: 'לא ניתן לשמור את האירועים. שום דבר לא יובא.'), with no exception text, as the invalid-file case does. The fake DAOs need no change: they inherit the default loop.

Tests (EventsFileIoTest):
- aDatabaseFailurePartwayThroughImportsNothing: real in-memory Room DB with an existing event; a SQL trigger RAISE(ABORT)s on the 2nd of 3 imported events, so the 1st was already inserted when it fails. Result saveFailed, DB holds only the existing event, no raw error text in the state. With @Transaction temporarily removed the test fails ([Existing, First]), so it detects partial imports.
- importIntoTheDatabaseSavesEveryNewEvent: real DB happy path, 3 imported + 1 skipped duplicate.
- anInsertThrowingPartwayIsReportedNotACrash: fake DAO whose 2nd insert throws: no crash, saveFailed.
- The existing import tests pass unchanged.

Gate: assembleDebug, testDebugUnitTest (1174 tests, 0 failures, 8 skipped), lintDebug and verifyRoborazziDebug all passed (BUILD SUCCESSFUL); log: /Users/daniel/.paseo/evidence/task-108/gate.log. Screenshots unchanged; I added none for the error dialog.

Emulator (Levana_Agent_Template_API_36_1, debug build of 47e602c4): My events > Events > More options > Import events > levana_events.json (2 events). The dialog said 'Import complete / Imported 2 events', and both events were listed. No Levana errors in logcat; the only fatal entry was a native crash in Google TTS. Evidence: /Users/daniel/.paseo/evidence/task-108/{import-dialog.png,import-dialog.xml,events-after-import.png,logcat-fatal.txt,levana_events.json}.
Limitation: I did not trigger the save-failure dialog on a device, because there is no practical way to make the database fail. Unit tests cover it.

CI run 50083313137 passed on master (76222845fda960d6ae0a725d77bd1643bf9bfcfe).
<!-- SECTION:NOTES:END -->
