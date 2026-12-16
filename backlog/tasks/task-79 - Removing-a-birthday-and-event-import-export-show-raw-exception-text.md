---
id: TASK-79
title: Removing a birthday and event import/export show raw exception text
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T08:00:10Z'
updated_date: '2026-12-16T12:15:46Z'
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
- [ ] #1 Removing a birthday after contacts permission was revoked leads to the permission path (TASK-57.29) and a deleted contact shows 'no longer exists', reusing ContactsAccessException from TASK-57.32; removeBirthday no longer reports success for a missing contact
- [ ] #2 Export and import failures show localized generic messages; no raw exception text reaches the user anywhere on the Events screen; covered by view-model tests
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
