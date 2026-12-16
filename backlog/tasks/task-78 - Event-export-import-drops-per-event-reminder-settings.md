---
id: TASK-78
title: Event export/import drops per-event reminder settings
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T06:05:46Z'
updated_date: '2026-12-16T11:48:28Z'
labels:
  - events
  - notifications
dependencies: []
priority: low
type: bug
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-10 (per-event reminders).

TASK-10 added three columns to personal_events: reminderEnabled, reminderDaysBefore and reminderTime (Room v2). EventSerializer (app/src/main/java/ninja/doskey/app/levana/data/EventSerializer.kt) still maps only title, Hebrew date, notes and useYahrzeitRules: PersonalEventDto has no reminder fields and the CSV header is fixed to 'title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules'.

Effect: exporting events and importing them (e.g. on a new phone) resets every event to the default reminder (on, on the day, 08:00). An event whose reminder was turned off comes back on.

Repro: create an event, set Reminder to 2 days before at 9:00 or turn it off, export to JSON or CSV, delete the event, import the file, open the event: it shows the defaults.

Owner note (2026-12-16): extreme backwards compatibility is not needed. Levana has few users and nobody has used the existing event export, so keep this simple: add the reminder fields to the export format and import them, without elaborate support for old files. Reading an old file must not crash (missing reminder fields can simply fall back to the defaults), but there is no need for versioned formats, migration code or dual CSV headers beyond what falls out naturally.

Direction: add the reminder fields to PersonalEventDto (with defaults) and to the CSV columns; export and import them; add round-trip tests in the existing serializer tests (reminder on/off, days before, time; JSON and CSV).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Exporting and importing events (JSON and CSV) keeps each event's reminder settings: on/off, days before and time
- [ ] #2 Round-trip tests cover both formats; an older file without reminder fields still imports (with default reminders) without crashing
<!-- AC:END -->
