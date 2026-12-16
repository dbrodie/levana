---
id: TASK-32
title: 'Notification stepper labels: singular and plural'
status: In Progress
assignee:
  - '@task-32-agent'
created_date: '2026-10-23T06:33:00Z'
updated_date: '2026-12-16T09:40:28Z'
labels:
  - i18n
  - settings
dependencies: []
references:
  - levana-851
priority: low
type: bug
ordinal: 32000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The noon label ('12:00 AM') from the original report was fixed in TASK-57.11. What's left: two stepper labels in Settings > Notifications don't handle singular and plural (lint PluralsCandidate).

- Candle lighting, hours before sunset (range 1..6, NotificationsSection.kt, settings_hours_before_sunset): reads '1 hours before sunset' and in Hebrew '1 שעות לפני השקיעה'. Make it a plurals resource: English 'one'/'other' ('1 hour before sunset', '%d hours before sunset'); Hebrew 'one' 'שעה אחת לפני השקיעה', 'two' 'שעתיים לפני השקיעה', 'many'/'other' '%d שעות לפני השקיעה'.
- Holidays, days before (range 0..14, settings_days_before_value): reads '0 days before' and '1 days before', Hebrew '1 ימים לפני'. Reuse what TASK-10 added for the event editor: event_reminder_on_the_day ('On the day') for 0 and the event_reminder_days_before plurals ('1 day before', '2 days before'; 'יום אחד לפני', 'יומיים לפני', '%d ימים לפני') for 1 and up. Remove settings_days_before_value and settings_hours_before_sunset once unused.

Also make the stepper's accessibility value (settings_stepper_action) use the same text. Unit tests for both labels at their boundaries in English and Hebrew; re-record only the Settings screenshot baselines whose text changes.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The hours-before-sunset label reads correctly for 1 and more in English and Hebrew (singular, Hebrew dual, plural)
- [ ] #2 The holiday days-before label reads 'On the day' at 0 and correct singular/dual/plural for 1 and more, reusing TASK-10's strings
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Add plurals settings_hours_before_sunset_count (en one/other; iw one/two/many/other) in localized_ui_strings.xml.
2. Add Context-based helpers in a new ui/settings/SettingsStepperLabels.kt: hoursBeforeSunsetLabel(context, hours) and holidayDaysBeforeLabel(context, days) (0 -> event_reminder_on_the_day, else event_reminder_days_before plurals).
3. Use them in NotificationsSection for valueText; the stepper buttons' stateDescription already takes valueText, so the accessibility value follows (settings_stepper_action is the button label: action + title, unchanged).
4. Remove settings_hours_before_sunset and settings_days_before_value (en+iw); update SettingsStepperRowTest.
5. Robolectric unit tests: hours 1,2,3,6 and days 0,1,2,3,14 in English and Hebrew.
6. Merge origin/master (TASK-57.30), re-record only changed Settings baselines, run build/test/lint/verifyRoborazzi, emulator check.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
2026-12-16 coordinator: TASK-57.11 fixed the noon label (now '12:00 PM') via the shared clock formatter; the missing plurals remain.
<!-- SECTION:NOTES:END -->

## Beads history

```json
{
  "_type": "issue",
  "id": "levana-851",
  "owner": "dbrodie@gmail.com",
  "created_by": "Daniel Brodie",
  "dependency_count": 0,
  "dependent_count": 0,
  "comment_count": 0,
  "original_status": "open",
  "original_priority": 3
}
```
