---
id: DRAFT-14
title: Removing a birthday and event import/export show raw exception text
status: Draft
assignee: []
created_date: '2026-12-16T08:00:10Z'
labels:
  - bug
  - design-review
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.32 (which fixed the same pattern on the Add birthday screen). `ui/events/EventsViewModel.kt` passes `e.message` into user-facing snackbars: `RemoveBirthdayFailed(e.message)` (line ~102, string `events_remove_birthday_failed` "Could not remove birthday: %1$s"), `ExportFailed(e.message)` (~127), `ImportFailed(e.message)` (~143) and `"Could not parse file: ${e.message}"` (~162, not localized). Removing a birthday after contacts permission was revoked would show the provider's "Permission Denial: … requires android.permission.READ_CONTACTS" text. Also `ContactBirthdayRepository.removeBirthday` still returns silently when the contact no longer exists (reported as success).

Proposal: reuse `ContactsAccessException` (data/ContactBirthdayRepository.kt, added in TASK-57.32) for removeBirthday (PermissionMissing → permission path, ContactNotFound → "no longer exists"), and give export/import failures localized generic messages without exception text. Not reproduced on a device; found by code reading.
<!-- SECTION:DESCRIPTION:END -->
