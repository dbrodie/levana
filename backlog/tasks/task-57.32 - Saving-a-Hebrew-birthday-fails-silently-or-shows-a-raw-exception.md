---
id: TASK-57.32
title: Saving a Hebrew birthday fails silently or shows a raw exception
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-02T14:27:00Z'
updated_date: '2026-12-16T07:40:11Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57
priority: medium
type: bug
ordinal: 102000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.23 ('contacts import failure'). No crash in either case.
1. Contact deleted between picking and Save: ContactBirthdayRepository.setBirthday returns early when getRawContactId(...) is null (data/ContactBirthdayRepository.kt:183), so the view model reports saveComplete and the screen closes as if saved; nothing is written and no message is shown. Evidence: /Users/daniel/.paseo/evidence/task-57.23/61-save-birthday-deleted-contact.png (list without the new contact).
2. Contacts permission revoked (system Settings) while the Add birthday screen is open: after the process restarts the picked contact is gone (expected), the picker still works, then Save shows the raw SecurityException text 'Permission Denial: reading com.android.providers.contacts.ContactsProvider2 uri … requires android.permission.READ_CONTACTS, or grantUriPermission()'. The existing-birthday check (TASK-51) did not run either, since loading the stored birthday failed. Evidence: /Users/daniel/.paseo/evidence/task-57.23/96-pick-contact-no-permission.png, /Users/daniel/.paseo/evidence/task-57.23/97-save-no-permission.png.

Expected: a user-facing error (contact no longer exists / contacts access needed, with the permission path from TASK-57.29), never a silent success or a raw exception message. The view model shows e.message for every failure (ContactBirthdayViewModel save/load), so other provider errors will look the same.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Saving to a contact that no longer exists shows an error and keeps the screen open
- [ ] #2 Without contacts permission the Add birthday screen asks for it instead of showing an exception message
- [ ] #3 No raw exception text is shown to the user; covered by unit tests on the view model
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Repository (data/ContactBirthdayRepository.kt): typed errors via sealed ContactsAccessException { PermissionMissing, ContactNotFound }. setBirthday throws PermissionMissing without permission and ContactNotFound when the lookup key no longer resolves (was a silent return). getBirthdayForContact throws PermissionMissing instead of returning null without permission (so the TASK-51 check is not skipped). SecurityException from the provider in setBirthday/getBirthdayForContact/resolveContact becomes PermissionMissing. hasContactsPermission becomes open for tests.
2. State: errorMessage: String? -> error: ContactBirthdayError? (CONTACT_GONE, CONTACTS_ERROR) and contactsPermissionMissing: Boolean. No exception text in state at all.
3. View model: pick/load/save map PermissionMissing -> contactsPermissionMissing, ContactNotFound -> CONTACT_GONE (screen stays open, contact cleared so Pick contact shows), anything else -> CONTACTS_ERROR. Edit-from-list load now caught too; a failed load keeps Save off (stored date unknown). New intent CheckContactsPermission (on resume and after a grant): sets/clears contactsPermissionMissing and, once granted, re-runs the stored-birthday load that failed for lack of permission (TASK-51 check), keeping date edits. Error cleared on a new contact choice and on Save. Save disabled while permission missing.
4. Screen: permission card (existing events_contacts_permission_* strings + PermissionBlockedNote + PermissionButton via rememberPermissionRequester(READ/WRITE_CONTACTS)); LifecycleResumeEffect dispatches CheckContactsPermission; error text from string resources (new birthday_contact_gone, birthday_contacts_error in en + iw).
5. Tests: VM unit tests for contact gone, permission missing on load (pick + edit), permission missing on save, other provider error (no raw text), re-check after grant re-runs TASK-51 check; repository test for ContactNotFound; update existing errorMessage tests. Roborazzi: permission card (en/he, incl. blocked) and contact-gone error.
6. Build/test/lint/verifyRoborazzi, emulator verification in en + he, evidence in /Users/daniel/.paseo/evidence/task-57.32/.
<!-- SECTION:PLAN:END -->
