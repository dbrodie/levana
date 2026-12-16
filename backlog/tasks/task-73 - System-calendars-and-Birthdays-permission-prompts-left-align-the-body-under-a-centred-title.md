---
id: TASK-73
title: >-
  System calendars and Birthdays permission prompts left-align the body under a
  centred title
status: Done
assignee: []
created_date: '2026-12-16T09:38:29Z'
updated_date: '2026-12-16T10:29:26Z'
labels:
  - ui
  - design-review
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.18 (pre-existing, not changed there). In PermissionRequest (CalendarSelectionScreen.kt) and the My events > Birthdays prompt (EventsScreen.kt) the column centres the title and button horizontally, but the multi-line body Text has no textAlign, so it reads start-aligned under a centred title. TASK-57.18's longer, three-line bodies make it more visible. Evidence: /Users/daniel/.paseo/evidence/task-57.18/en_settings_system_calendars.png, he_my_events_birthdays.png; baselines settings_system_calendars_*.png, app_events_birthdays_*.png. Figma frames 29:2524 and 23:794 show the same.

Proposal: decide in Figma whether the body should be centred (TextAlign.Center) and apply it to both prompts.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The permission prompt bodies on System calendars (incl. the Agenda's Choose calendars) and My events > Birthdays are centred like their titles, in English and Hebrew
- [x] #2 Affected screenshot baselines and the matching Figma frames are updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Add textAlign = TextAlign.Center to the body Text in PermissionRequest (CalendarSelectionScreen.kt) and the Birthdays prompt (EventsScreen.kt).
2. Add birthday ContactsPermissionCard (TASK-57.32): title is start-aligned in a plain Column, so leave unchanged.
3. Re-record only the changed baselines; update Figma 29:2524 and 23:794 body alignment.
4. Build/test/lint/verifyRoborazzi; emulator check EN + HE.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implementation: textAlign = TextAlign.Center on the body Text in PermissionRequest (CalendarSelectionScreen.kt, shared with the Agenda's Choose calendars) and the My events > Birthdays prompt (EventsScreen.kt). Add birthday ContactsPermissionCard (TASK-57.32) left unchanged: its title is start-aligned too.
Baselines re-recorded (8 changed, all others identical): settings_system_calendars_{en_light,he_dark}, settings_system_calendars_permission_blocked_{en_light,he_dark}, app_events_birthdays_{en_light,he_dark}, app_events_birthdays_permission_blocked_{en_light,he_dark}.
Figma: body text nodes 29:2543 (frame 29:2524) and 23:834 (frame 23:794) set to CENTER alignment; nothing else changed.
Verification on the working tree on top of b97467f (code change committed in the same commit as these notes): assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug passed (exit 0). Emulator (own instance emulator-5580, API 36): System calendars and My events > Birthdays prompts centred in English light and Hebrew dark. Evidence: /Users/daniel/.paseo/evidence/task-73/{en_system_calendars,en_my_events_birthdays,he_system_calendars,he_my_events_birthdays}.png
Limitation: the Agenda's Choose calendars route uses the same PermissionRequest composable and was not opened separately on the device.

2026-12-16 coordinator: merged in aa350f5; local gate passed. CI run 49773551125 (6d0fc90) failed on a lint/KSP byRounds race unrelated to this change (DRAFT-21); run 49774443719 (1c51a0a, which includes this merge) passed.
<!-- SECTION:NOTES:END -->
