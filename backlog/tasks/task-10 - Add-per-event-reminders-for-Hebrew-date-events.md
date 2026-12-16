---
id: TASK-10
title: Add per-event reminders for Hebrew-date events
status: In Progress
assignee:
  - '@claude'
created_date: '2026-10-21T11:19:32Z'
updated_date: '2026-12-16T05:24:21Z'
labels:
  - curated-import
  - source-specs
dependencies: []
references:
  - levana-hlf
priority: low
type: feature
ordinal: 10000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decision (2026-12-16): configurable reminders apply only to Levana's own Hebrew-date events (My events: yahrzeits and other Hebrew-date events, the Room PersonalEvent entity). Contact birthdays (stored in the phone's contacts via ContactBirthdayRepository) are out of scope and keep today's category-level behaviour unchanged.

Today: one global 'Personal events' switch in Settings > Notifications; DailyNotificationWorker.handlePersonalEvents posts a reminder on the day for every event (and every contact birthday) at the daily run, with no per-event control.

Wanted:
- Each Hebrew-date event can set: reminders on/off, advance notice (on the day, or N days before), and the time of day. New events default to today's behaviour (on, on the day, the current default time), so existing users see no change until they edit an event.
- The global 'Personal events' switch stays the master switch: off means no event reminders at all, regardless of per-event settings. Notification permission handling follows TASK-57.29.
- Settings persist in Room with a safe migration (existing rows get the defaults; follow the data-safety rules from TASK-3 and add a migration test with an exported schema).
- Delivery uses the existing notification stack (WorkManager + AlarmManager); editing, disabling or deleting an event reconciles its pending reminders without touching other events, contact birthdays, holidays or Omer reminders. Travel and clock changes keep working (see TASK-17, TASK-18, TASK-33/34 for the existing reconciliation rules).
- Advance-notice wording: 'Moshe ben Avraham's yahrzeit is tomorrow / in 3 days' vs 'today', in English and Hebrew, with correct Hebrew plurals; the event's Hebrew date and, for yahrzeits, the yahrzeit rules decide the target day.
- UI: the event editor gets a Reminder section (switch, days-before stepper reusing the existing notification stepper, time picker following the device 12/24-hour setting). Design in Figma first per specs/FIGMA.md on a task page, then implement. Check whether the event editor appears in store screenshots and label store-listing if so.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Each Hebrew-date event (yahrzeit or other) can turn its reminder on/off and set advance notice and time of day; contact birthdays are unchanged
- [ ] #2 Choices persist through a tested Room migration; existing events keep today's behaviour by default; the global Personal events switch remains the master switch
- [ ] #3 Editing, disabling or deleting an event reconciles only its own pending reminders; delivery verified on an emulator in English and Hebrew, including an advance-notice reminder
<!-- AC:END -->

## Beads history

```json
{
  "_type": "issue",
  "id": "levana-hlf",
  "spec_id": "specs/TASKS.md",
  "owner": "dbrodie@gmail.com",
  "created_by": "Daniel Brodie",
  "external_ref": "specs-import:original-18",
  "metadata": {
    "import_key": "original-18",
    "review_basis": "documents-only",
    "import_source": "specs/TASKS.md — original backlog #18 (Open)"
  },
  "dependency_count": 0,
  "dependent_count": 0,
  "comment_count": 0,
  "original_status": "open",
  "original_priority": 2
}
```
