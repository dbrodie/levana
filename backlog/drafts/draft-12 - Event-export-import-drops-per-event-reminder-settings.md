---
id: DRAFT-12
title: Event export/import drops per-event reminder settings
status: Draft
assignee: []
created_date: '2026-12-16T06:05:46Z'
labels:
  - events
  - notifications
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-10 (per-event reminders).

TASK-10 added three columns to personal_events: reminderEnabled, reminderDaysBefore and reminderTime (Room v2). EventSerializer (app/src/main/java/ninja/doskey/app/levana/data/EventSerializer.kt) still maps only title, Hebrew date, notes and useYahrzeitRules: PersonalEventDto has no reminder fields and the CSV header is fixed to 'title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules'.

Effect: exporting events and importing them (e.g. on a new phone) resets every event to the default reminder (on, on the day, 08:00). An event whose reminder was turned off comes back on.

Repro: create an event, set Reminder to 2 days before at 9:00 or turn it off, export to JSON or CSV, delete the event, import the file, open the event: it shows the defaults.

Suggested direction: add optional reminder fields to PersonalEventDto with defaults (old files keep importing); for CSV, accept both the old header and a new one with three extra columns. Add round-trip tests in the existing serializer tests.
<!-- SECTION:DESCRIPTION:END -->
