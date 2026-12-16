---
id: TASK-73
title: >-
  System calendars and Birthdays permission prompts left-align the body under a
  centred title
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T09:38:29Z'
updated_date: '2026-12-16T10:02:06Z'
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
- [ ] #1 The permission prompt bodies on System calendars (incl. the Agenda's Choose calendars) and My events > Birthdays are centred like their titles, in English and Hebrew
- [ ] #2 Affected screenshot baselines and the matching Figma frames are updated
<!-- AC:END -->
