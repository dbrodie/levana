---
id: TASK-57.4.7
title: >-
  My events list and editor: look, delete placement, Save in the top bar (E2,
  E6)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:52Z'
updated_date: '2026-12-17T23:16:50Z'
labels:
  - design-review
  - store-listing
dependencies: []
parent_task_id: TASK-57.4
ordinal: 121000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 E2 + E6 (owner 2026-12-17).
- E2: every My events row has a delete icon; with it gone the list would be bare names. Design a list that looks good (e.g. secondary line with date/kind) and choose where delete lives based on what looks good — likely in the editor's top bar.
- E6: move Save from the full-width bottom button to the editor's top app bar; when Save is disabled, show why (hint under Title).
Figma task page and owner acceptance first, then implement.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Design accepted by the owner on a Figma task page
- [x] #2 Events list rows look complete without a delete icon on each row (or per the accepted design)
- [x] #3 Editor has Save (and delete for existing events) in the top bar; disabled Save explains why
- [x] #4 Delete still asks for confirmation
- [x] #5 Screenshots re-recorded; Figma updated
- [x] #6 Birthdays tab rows and the birthday editor follow the same design (date tile rows without Delete; text Save + overflow Delete with confirmation in the editor top bar; disabled Save explains why)
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Phase 1 — design (Figma task page "TASK-57.4.7 — My events list and editor: delete placement, Save in the top bar (E2, E6)", node 199:29279). Three options, each with the Events list, Add event (title blank, Save disabled + hint) and Edit event, EN + HE light. Screenshots: /Users/daniel/.paseo/evidence/task-57.4.7/design/option-{A,B,C}.png.
- Option A: current cards without Delete; lines = name / Hebrew date / kind (yahrzeit only) + "Next: <date>" (next occurrence, already computed for Show in calendar). Editor top bar: back, title, Delete icon (existing events only), filled Save. Delete opens the existing confirmation dialog.
- Option B: cards with a Hebrew date tile (day + month), name, kind + next date. Editor top bar: text Save + overflow menu holding Delete (existing events only).
- Option C: one grouped list (dividers, no per-row cards), 40dp kind avatar, overline kind, name, Hebrew date · next date. Editor: filled Save in the top bar; "Delete event" outlined (error) button at the end of the form.
- All options: the full-width bottom Save/Update button goes; Save is disabled while the title is blank and the Title field shows "Enter a title to save" as supporting text. Show in calendar stays on each row. Tap a row = edit (unchanged).
Phase 2 (after owner acceptance): Save/Delete actions registered into LevanaTopBar from AddEditEventScreen via the existing onRegisterTopBarActions slot (NavHost passes it); keep TASK-92 save guard (isSaving/saved) and saveFailed message; delete via a new AddEditEventIntent + repository delete in the view model, confirmation dialog in the editor; remove the row Delete from EventCard. Pure function for Save-enabled / hint state with unit tests. Re-record Roborazzi baselines, emulator check (EN + HE), move accepted frames into production Figma.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision 2026-12-17: Option B accepted (Hebrew date tile list; editor with text Save + overflow menu holding Delete, with confirmation). Apply the same design to the Birthdays tab rows and the birthday editor in this task.

Store listing: store screenshot 7 (7_event-date-picker.png, event editor with date picker) shows the editor top bar, which now has Save (and no bottom Save button); refresh at release. Walkthrough not affected.

Verification (tested commit 23bd76c8):
- Gate: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug passed (exit 0); lint shows only pre-existing issues.
- New unit tests: AddEditEventViewModelTest (title hint / Save enabled, busy states, delete only for stored events, delete once + close, failed delete retryable, already-gone event, process death after delete); ContactBirthdayErrorsTest (canSave/canRemove, remove once, failure without raw text, missing permission, deleted contact); MyEventsRowsTest (rows have no delete and open the editor, tile semantics, meta line, full-date fallback, show in calendar, tileParts).
- Roborazzi: 48 baselines re-recorded (editors, event reminder, picker, foldable add event, events lists, import error, birthday contact gone). Before/after copies: /Users/daniel/.paseo/evidence/task-57.4.7/{before,after}/.
- Emulator (Levana_Agent_Template_API_36_1, headless, debug APK of 23bd76c8): EN Add event shows disabled Save + 'Enter a title to save'; typing a title enables Save and saving returns to the list; row shows tile + 'Next: …'; Edit event ⋮ > Delete asks for confirmation, Cancel keeps and Delete removes. HE (app locale iw): RTL add screen, list row and 'מחיקה' menu correct. No app crashes in logcat. Screenshots: /Users/daniel/.paseo/evidence/task-57.4.7/emulator/01–11.
- Limitation: birthday editor not checked on the device (emulator has no contacts); covered by Roborazzi (app_contact_birthday, events_sorted_birthdays, events_birthday_contact_gone) and unit tests.
- Production Figma (file E1IFrxKcldXbXnvXy5Nzhd): component 'My events / List card' (161:11940) reworked with Date tile + Day/Month/Meta props; new components 'Editor top bar' (199:29321), 'Title field + hint' (199:29336), 'Delete event dialog' (199:29367). Light (4:3), Dark (37:73) and Hebrew (44:73) list cards, Add/Edit event, date-picker-from-form and Add birthday frames updated (Save in the top bar, bottom button removed, hints); new 'Birthday / Edit birthday' frames 212:9243 (Light) and 213:8289 (Dark). Screenshots: /Users/daniel/.paseo/evidence/task-57.4.7/figma/.
- Handover: backlog/handover/TASK-57.4.7.md (3 proposed drafts).

CI run 50180530085 passed on master (fb72918f3a49f9ff5975c6f5f88bb33e2b8be95e).
<!-- SECTION:NOTES:END -->
