---
id: TASK-78
title: Event export/import drops per-event reminder settings
status: Done
assignee: []
created_date: '2026-12-16T06:05:46Z'
updated_date: '2026-12-16T12:31:19Z'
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
- [x] #1 Exporting and importing events (JSON and CSV) keeps each event's reminder settings: on/off, days before and time
- [x] #2 Round-trip tests cover both formats; an older file without reminder fields still imports (with default reminders) without crashing
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. PersonalEventDto: add reminderEnabled (true), reminderDaysBefore (0), reminderTime (minutes after midnight, 480) with the entity defaults, so JSON without them decodes to the default reminder.
2. EventSerializer: map the three fields in toDto/toEntity; CSV header gains reminderEnabled,reminderDaysBefore,reminderTime. On import the header must be the current one or the old six-column one (its prefix); rows must have as many fields as the header, missing reminder columns fall back to defaults. Validate imported reminders (days 0..14, time 0..1439, booleans true/false) with the existing require() style; error handling otherwise unchanged (TASK-79).
3. Tests in EventSerializerTest: JSON and CSV round trips with reminder off / 2 days before at 9:00 / defaults; old-format JSON and CSV import with default reminders; out-of-range reminder rejected.
4. Build/test/lint/roborazzi; emulator export-delete-import check.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implementation: PersonalEventDto gains reminderEnabled/reminderDaysBefore/reminderTime with the entity defaults (on, on the day, 480 = 8:00), so JSON without them imports with the default reminder. JSON export now uses encodeDefaults = true, so every field (including default reminders, notes, useYahrzeitRules) is written explicitly and a backup doesn't depend on future defaults. CSV header gains reminderEnabled,reminderDaysBefore,reminderTime; import accepts that header or the old six-column one (rows must match the header's column count; missing reminder columns -> defaults). Imported reminders are validated like dates (days 0..14, time 0..1439, booleans true/false); error handling otherwise unchanged (TASK-79).

Tested commit: 8344d87 (code 37a4328 + encodeDefaults follow-up).
- ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug: BUILD SUCCESSFUL (no lint crash).
- New EventSerializerTest cases: JSON and CSV round trips (2 days before 9:00; off with 14 days 23:59; defaults), old-format JSON and six-column CSV import with default reminders, column-count mismatch, impossible reminder values rejected. Existing six-column CSV tests still pass unchanged.
- Emulator (Levana_Agent_Template_API_36_1, debug build of 8344d87): created TwoDays9am (2 days before, 9:00 AM) and ReminderOff (reminder off) in the editor; exported JSON and CSV (files show all reminder fields); deleted both; imported CSV -> 'Imported 2 events', editors show 2 days before / 9:00 AM and reminder off; deleted again, imported JSON -> same. Limitation: no sqlite3 on the emulator, so the hidden days/time of the reminder-off event were checked via the exported files and unit tests, not the DB.
Evidence: /Users/daniel/.paseo/evidence/task-78/ (levana_events.json, levana_events.csv, 01..08 screenshots).

2026-12-16 coordinator: merged; local gate passed (--no-daemon); CI on master passed (run 49795992417).
<!-- SECTION:NOTES:END -->
