---
id: TASK-134.2
title: 'Custom zmanim method: copy a preset and edit its rows'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-28T14:13:19Z'
updated_date: '2026-12-28T19:42:03Z'
field_updated_at:
  status: '2026-12-28T19:42:03.710Z'
  assignee: '2026-12-28T14:13:28.332Z'
  content: '2026-12-28T19:29:42.509Z'
labels:
  - zmanim
  - halacha
  - settings
  - store-listing
dependencies:
  - TASK-134.1
parent_task_id: TASK-134
ordinal: 162000
workflow_history:
  - at: '2026-12-28T14:13:20Z'
    status: To Do
  - at: '2026-12-28T14:13:28Z'
    from: To Do
    status: In Progress
  - at: '2026-12-28T19:23:51Z'
    checked: {ac: [1, 2, 3]}
  - at: '2026-12-28T19:29:04Z'
    checked: {ac: [4]}
  - at: '2026-12-28T19:42:03Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The Custom method from TASK-134's notes, on the engine from TASK-134.1. Custom starts as a copy of one preset; the user edits each row's formula (kind, number, before/after) from a fixed row set; Magen Avraham day setting plus a per-time checkbox 'Also show the Magen Avraham time' on Shema, tefillah, mincha gedolah, mincha ketanah and plag. No generated rule text; the details page shows 'Custom, based on <preset>' and each row's formula in short form. No coherence enforcement. Store listing: a new Settings screen (the zmanim method chooser gains Custom).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Settings > Zmanim method offers Custom; choosing it asks which preset to start from and opens the Custom screen
- [x] #2 The Custom screen lists the fixed rows with their formulas; each row's editor sets kind, number and before/after; rows can be turned off; MGA day setting and per-time MGA checkboxes as designed
- [x] #3 The custom method is saved (survives restart), drives the day panel, widgets, reminders, fasts and Shabbat ends, and the details page shows it
- [x] #4 Owner approved the screens from renders (EN/HE, light/dark, 200%) before final implementation; baselines and the gate pass
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Phase 1 (design only, no engine code; TASK-134.1 in parallel):
1. Write stateless design-mock composables with fake EN/HE data in the test source set (uncommitted): chooser dialog with Custom, 'start from which preset' dialog, Custom screen (two layouts: flat Settings list vs grouped cards), row editor (bottom sheet vs full-screen page; kinds: sun degrees / fixed minutes / seasonal minutes / seasonal hours into a day / same as another row ± minutes; number; before sunrise/after sunset; basis sea level/city height; a live 'today' preview), Magen Avraham day setting, per-time 'Also show the Magen Avraham time' checkboxes, and the Custom details page ('Custom, based on <preset>', formulas in short form).
2. Render with a Roborazzi JVM test to /tmp/task-134.2/renders (EN light, HE dark at 393dp; 200% for the Custom screen and editor), write a README index, compare against specs/DESIGN.md.
3. Message the coordinator with paths and owner questions; wait for approval.
Phase 2 (after approval and TASK-134.1 merged): build on 134.1's data model: Custom storage (DataStore), ViewModel/Intent/State, navigation route, strings EN/HE, details page, baselines, gate.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Phase 2 (implementation), on master 8b456113 + plan commit 1d910dd6:
- Storage: DataStore keys zmanim_custom_method (MethodDefinitionJson) and zmanim_custom_selected; choosing a preset keeps Custom unselected; an unreadable Custom falls back to the preset. CalendarContext.customMethod carries the selected Custom to every ZmanimRepository call (day panel, Zmanim screen, Agenda, widgets, reminders and daily notification, fasts, Shabbat/Yom Tov ends, Halachic times, details page).
- Engine: ZmanimMethodCalendar(isCustom) gives short-form rules, the 'Custom, based on X' summary and Changed flags. New MethodDefinition.hidden (default empty, older JSON decodes): a switched-off time keeps its formula, isn't shown (no line, no card time), still feeds the times that refer to it (found in the renders: Havdalah RT is 'same as Tzeit RT'). Line times used beyond display (sunset for the start of the holy days) ignore hidden. Times a formula refers to that the method lacks are added hidden.
- UI: Custom screen (layout B, off rows dimmed in place, Changed tag, MGA checkboxes), editor ModalBottomSheet with chips (kinds, values + Other, horizon, day, target, offset) and the MGA day in the same sheet; chooser's sixth Custom row, 'Start from which method?', ⋮ 'Start again from a method' with confirmation; details page for Custom. EN/HE strings. The sheet takes focus itself on opening so the number field doesn't raise the keyboard (Robolectric focused it; not verified on a device).
- Deliberate difference: an unchanged copy of Sephardi made abroad calls sunrise 'Netz hachama', not 'Netz hachama (sea level)' (nothing in it is from a height); time and key identical.
Verification (working tree on 1d910dd6, before commit): gate assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug BUILD SUCCESSFUL, 1571 tests 0 failures 12 skipped, lint 0 errors (59 warnings, none in the change). New tests: CustomMethodEquivalenceTest (5 presets x 17 golden places x 183 dates: lines to the nanosecond, Shabbat card, candle lighting, fast, holy-day end/start, Halachic times, details rows), CustomMethodStorageTest (6), CustomMethodEditingTest (13), MethodDefinitionJsonTest (hidden), TopBarTitlesTest. Golden and engine tests unchanged and passing. Baselines: 23 custom_method_* (EN light, HE dark, 200% for screen and sheets) and settings_dialog_zmanim_method_* re-recorded (Custom row). Renders compared against DESIGN.md (Components updated). Copies with index: /tmp/task-134.2/final/README.md; sent to coordinator for owner approval.
Store listing: Settings → Zmanim method gains a sixth option, Custom, with its own screen (edit any time's calculation); the settings_dialog_zmanim_method screenshot changes.

Owner approved the final renders in /tmp/task-134.2/final/ (relayed by the coordinator, 2026-12-28). Top-bar check (coordinator): CustomMethodAppScreenshotTest goes through MainActivity, Settings → Zmanim method → Custom → Start from → Continue, and shows the Custom screen under the app's top bar (title 'Custom'/'מותאם אישית', back, details ⓘ, ⋮ with 'Start again from a method') and the Start again confirmation; baselines custom_method_app_{screen,menu,start_again}_{en_light,he_dark}.png, copies at /tmp/task-134.2/final/topbar_*.png. Gate re-run after adding it: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug BUILD SUCCESSFUL, 1573 tests 0 failures 12 skipped, lint 0 errors.

Handover drafts filed at merge: DRAFT-92 DRAFT-93 DRAFT-94 DRAFT-95
<!-- SECTION:NOTES:END -->
