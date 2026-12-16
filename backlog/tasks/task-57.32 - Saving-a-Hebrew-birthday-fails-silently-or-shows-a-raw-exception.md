---
id: TASK-57.32
title: Saving a Hebrew birthday fails silently or shows a raw exception
status: Done
assignee:
  - '@claude'
created_date: '2026-11-02T14:27:00Z'
updated_date: '2026-12-16T08:08:40Z'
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
- [x] #1 Saving to a contact that no longer exists shows an error and keeps the screen open
- [x] #2 Without contacts permission the Add birthday screen asks for it instead of showing an exception message
- [x] #3 No raw exception text is shown to the user; covered by unit tests on the view model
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implemented on branch task-57.32-birthday-save-errors, commit 7269b0a (tested build = that tree).

Changes
- data/ContactBirthdayRepository.kt: sealed ContactsAccessException {PermissionMissing, ContactNotFound}. setBirthday throws ContactNotFound when the lookup key no longer resolves (was a silent return) and PermissionMissing without permission; getBirthdayForContact throws PermissionMissing instead of returning null (which used to skip the TASK-51 check); provider SecurityException → PermissionMissing in setBirthday/getBirthdayForContact/resolveContact. hasContactsPermission is open.
- State: errorMessage: String? replaced by error: ContactBirthdayError? (CONTACT_GONE, CONTACTS_ERROR) + contactsPermissionMissing. No exception text is held in state at all.
- View model: pick/load/save map typed failures; contact gone clears the contact (Pick contact returns, date kept, screen stays open); any other failure → one generic message. The edit-from-list load is now caught too (previously uncaught) and a failed load keeps Save off. New intent CheckContactsPermission (on resume and after a grant) re-runs the load that failed for lack of permission, keeping date edits. Save off while permission is missing; error cleared on a new contact and on Save.
- Screen: permission card (title events_contacts_permission_title, new birthday_contacts_permission_description, PermissionBlockedNote, PermissionButton via rememberPermissionRequester(READ/WRITE_CONTACTS)); new strings birthday_contact_gone, birthday_contacts_error (en + iw, plural imperative as existing Hebrew copy).

Tests
- ContactBirthdayErrorsTest (8): contact gone (add + from list), permission missing on pick check (then grant re-runs TASK-51 check), on edit load (edits kept), on save, on resume, on pick; other provider error on save/load/edit load/pick → generic; asserts raw text never in state.
- ContactBirthdayRepositoryIoTest: deleted contact → ContactNotFound, nothing written; no permission → PermissionMissing; provider SecurityException → PermissionMissing. FakeContactsProvider gained contactDeleted/refusal knobs. Existing ViewModelIoTest assertions moved from errorMessage to typed errors.
- Roborazzi (new, ContactBirthdayErrorScreenshotTest): app_contact_birthday_contact_gone, _permission, _permission_blocked (en_light, he_dark); blocked test also asserts Open settings opens app details.
- set -a && . ./.env && set +a && ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug → BUILD SUCCESSFUL, 986 tests, 0 failures (log: /Users/daniel/.paseo/evidence/task-57.32/gradle-full.log).

Emulator (own headless Levana_Agent_Template_API_36_1, debug build of 7269b0a), evidence /Users/daniel/.paseo/evidence/task-57.32/:
- Case 1 EN: picked David Levi, deleted him via content provider, Save → 'This contact no longer exists. Pick another contact.', screen stays, Pick contact shown (01, 02); picked Miriam Katz, Save → listed (03). HE: same with Noam Adler (09, 10).
- Case 2 EN: Add birthday open with a picked contact, revoked Contacts in system Settings (04), process restarted; returning shows the permission card, Save disabled (05); picker still works, picked Yael Stern (stored birthday 12 Sivan 5750) → card stays, Save off (06); denied → Open settings + blocked note (07); Open settings → allowed → back: TASK-51 check ran, Edit birthday with the existing-birthday notice (08). HE: same flow, revoked in Settings with the screen open, denied to blocked, granted in Settings, notice for Miriam Katz (11–14). No app SecurityException/FATAL in logcat.
- Clean install, grant from Events, first pick shows the existing-birthday notice (15).

Limitations: the save-path PermissionMissing cannot be reached on a device without a race (revoking kills the process and the resume check shows the card first); it is covered by unit tests only. In the very first EN run one pick from the auto-opened picker did not apply (screen stayed empty); not reproduced afterwards, including from a clean install (15), probably a tap before the picker list settled; not investigated further. With a failed load when opened from the list, the editor shows Pick contact (state has no contact yet) under the Edit birthday title, as before. No store-listing impact (new error states only).
Handover: backlog/handover/TASK-57.32.md (one draft: raw e.message in Events remove/import/export).

2026-12-16 coordinator: handover draft filed as DRAFT-14 (Events screen raw exception text on remove/import/export).

2026-12-16 coordinator: merged in 647f705; local gate passed; CI on master passed (run 49749288114).
<!-- SECTION:NOTES:END -->
