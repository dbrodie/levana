---
id: TASK-79
title: Removing a birthday and event import/export show raw exception text
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T08:00:10Z'
updated_date: '2026-12-16T12:39:03Z'
labels:
  - bug
  - design-review
dependencies: []
priority: low
type: bug
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.32 (which fixed the same pattern on the Add birthday screen). `ui/events/EventsViewModel.kt` passes `e.message` into user-facing snackbars: `RemoveBirthdayFailed(e.message)` (line ~102, string `events_remove_birthday_failed` "Could not remove birthday: %1$s"), `ExportFailed(e.message)` (~127), `ImportFailed(e.message)` (~143) and `"Could not parse file: ${e.message}"` (~162, not localized). Removing a birthday after contacts permission was revoked would show the provider's "Permission Denial: … requires android.permission.READ_CONTACTS" text. Also `ContactBirthdayRepository.removeBirthday` still returns silently when the contact no longer exists (reported as success).

Proposal: reuse `ContactsAccessException` (data/ContactBirthdayRepository.kt, added in TASK-57.32) for removeBirthday (PermissionMissing → permission path, ContactNotFound → "no longer exists"), and give export/import failures localized generic messages without exception text. Not reproduced on a device; found by code reading.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Removing a birthday after contacts permission was revoked leads to the permission path (TASK-57.29) and a deleted contact shows 'no longer exists', reusing ContactsAccessException from TASK-57.32; removeBirthday no longer reports success for a missing contact
- [x] #2 Export and import failures show localized generic messages; no raw exception text reaches the user anywhere on the Events screen; covered by view-model tests
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Repository: removeBirthday runs through contactsAccess (PermissionMissing without permission or on a provider SecurityException) and throws ContactNotFound when the lookup key no longer resolves (was a silent success). A contact that exists but has no birthday row stays a no-op success.
2. State: EventsMessage loses every exception-text field: ExportFailed and RemoveBirthdayFailed become objects, ImportFailed folds into ImportReadFailed, new BirthdayContactGone; ImportResult.error: String -> invalidFile: Boolean.
3. View model: remove maps PermissionMissing -> hasContactsPermission=false (the Birthdays tab shows the TASK-57.29 permission card; no reload that would flip it back), ContactNotFound -> BirthdayContactGone + reload, anything else -> RemoveBirthdayFailed + reload. Export/read failures -> generic messages; parse/validation failure -> ImportResult(invalidFile = true).
4. Screen + strings (en + iw): generic export/remove failure text without %1$s, new events_birthday_contact_gone and events_import_invalid_file; unused events_import_failed removed.
5. Tests: VM tests for remove without permission, contact gone, other provider error, export failure, import read failure, unparsable file, file failing validation; all assert the exception text never reaches state. Repository test for removeBirthday ContactNotFound/PermissionMissing. Roborazzi (en light, he dark) for the invalid-file dialog and the contact-gone snackbar.
6. Merge origin/master (TASK-78), full gradle gate incl. verifyRoborazziDebug, emulator check en + he; evidence in /Users/daniel/.paseo/evidence/task-79/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implemented on branch task-79-events-raw-errors. Tested commit fb4cebe (fix commit a5dd566 merged with origin/master, including TASK-78 and TASK-57.17).

Changes
- data/ContactBirthdayRepository.kt: removeBirthday goes through contactsAccess like setBirthday. It throws PermissionMissing when permission is missing or the provider refuses (SecurityException), and ContactNotFound when the lookup key no longer resolves (before, it returned silently as a success). A contact that exists but has no birthday is still a no-op success.
- EventsState: no message carries exception text. ExportFailed and RemoveBirthdayFailed are now objects, ImportFailed(detail) folds into the existing ImportReadFailed, and BirthdayContactGone is new. ImportResult.error: String becomes invalidFile: Boolean.
- EventsViewModel: on remove, PermissionMissing sets hasContactsPermission=false, so the Birthdays tab shows the TASK-57.29 permission card (no snackbar, and no reload that would flip it back). ContactNotFound shows 'This contact no longer exists.' and reloads; any other failure shows a generic message and reloads. Export and read failures show generic messages. A parse or validation failure, including TASK-78's new reminder validation, shows the invalid-file dialog. The non-localized 'Could not parse file: …' is gone.
- Strings (en + iw): events_export_failed and events_remove_birthday_failed no longer take %1$s ('Export failed. Please try again.', 'Could not remove the birthday. Please try again.'). New: events_birthday_contact_gone and events_import_invalid_file ('This is not a valid Levana events file. Nothing was imported.'). The unused events_import_failed is removed. Export format unchanged.

Tests
- EventsFileIoTest (VM): remove without permission (permission card, no message, denial text absent), contact gone, other provider error, export failure, import read failure, unparsable JSON, CSV failing validation (day 31). Each asserts the exception text never appears in the state.
- ContactBirthdayRepositoryIoTest: removeBirthday on a deleted contact gives ContactNotFound with no delete. No permission and a provider refusal give PermissionMissing. A contact without a birthday is a no-op.
- Roborazzi EventsErrorScreenshotTest: events_birthday_contact_gone and events_import_invalid_file (en_light, he_dark).
- set -a && . ./.env && set +a && ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug → BUILD SUCCESSFUL on fb4cebe, 1112 tests, 0 failures (log /Users/daniel/.paseo/evidence/task-79/gradle-full-merged.log; the pre-merge run on a5dd566 is gradle-full.log).

Emulator (own headless Levana_Agent_Template_API_36_1, debug build of a5dd566; the merge adds only TASK-78 serializer changes and TASK-57.17), evidence /Users/daniel/.paseo/evidence/task-79/:
- EN: deleted Rivka's contact through the provider and removed her birthday → 'This contact no longer exists.', and the list drops her (01, 02). Revoked contacts with pm revoke (the process is killed) → My events shows the permission card, so removal can't be attempted (04). Granted from the card → list back (05). Imported broken-events.json and day-31-events.csv → 'Import failed / This is not a valid Levana events file. Nothing was imported.' (06, 07).
- HE: contact gone → 'איש הקשר הזה כבר לא קיים.' (08); after a revoke → permission card (09); broken JSON → invalid-file dialog (10). No FATAL or app exceptions in logcat.

Limitations: on a device, removing a birthday while permission is missing can't be reached. A revoke kills the process and the screen then shows the permission card first. 'appops set … deny' was tried to make the provider refuse while the screen was open, but Android ignores it for runtime contacts permissions, and that removal succeeded (03 shows the list after it). That path is covered by unit tests only, as in TASK-57.32. No store-listing impact (new error states only).
Handover: backlog/handover/TASK-79.md (one draft: a database failure during import is uncaught).

2026-12-16 coordinator: handover draft filed as DRAFT-39 .

2026-12-16 coordinator: merged; local gate passed (--no-daemon); CI on master passed (run 49797600680).
<!-- SECTION:NOTES:END -->
