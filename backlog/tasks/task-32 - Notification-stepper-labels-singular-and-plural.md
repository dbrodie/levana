---
id: TASK-32
title: 'Notification stepper labels: singular and plural'
status: Done
assignee:
  - '@claude'
created_date: '2026-10-23T06:33:00Z'
updated_date: '2026-12-16T10:00:58Z'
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
- [x] #1 The hours-before-sunset label reads correctly for 1 and more in English and Hebrew (singular, Hebrew dual, plural)
- [x] #2 The holiday days-before label reads 'On the day' at 0 and correct singular/dual/plural for 1 and more, reusing TASK-10's strings
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Replace the settings_hours_before_sunset string with a plurals resource of the same name (en one/other; iw one 'שעה אחת', two 'שעתיים', many/other '%d שעות').
2. Add Context-based helpers in ui/settings/SettingsStepperLabels.kt: hoursBeforeSunsetLabel(context, hours) and holidayDaysBeforeLabel(context, days) (0 -> event_reminder_on_the_day, else event_reminder_days_before plurals).
3. Use them in NotificationsSection for valueText. The stepper buttons' stateDescription already takes valueText, so the TalkBack value follows (settings_stepper_action is the buttons' label, action + title, and stays as is).
4. Remove settings_days_before_value (en+iw); update SettingsStepperRowTest.
5. Robolectric unit tests: hours 1,2,3,6 and days 0,1,2,3,14 in English and Hebrew.
6. Merge origin/master (TASK-57.30), re-record only the changed Settings baselines, run build/test/lint/verifyRoborazzi, emulator check.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
2026-12-16 coordinator: TASK-57.11 fixed the noon label (now '12:00 PM') via the shared clock formatter; the missing plurals remain.

2026-12-16 task agent: implemented and verified.
- Code: ui/settings/SettingsStepperLabels.kt (hoursBeforeSunsetLabel, holidayDaysBeforeLabel) used by NotificationsSection. settings_hours_before_sunset is now a plurals resource; settings_days_before_value is removed. The steppers' TalkBack value (the buttons' stateDescription) is the same valueText. settings_stepper_action is the buttons' label (action, title), so it did not need to change.
- Tests: SettingsStepperLabelsTest (hours 1/2/3/6, days 0/1/2/3/14, English and Hebrew); SettingsStepperRowTest adds stateDescription checks for 'On the day' at 0 and '1 hour before sunset' at 1.
- Baselines re-recorded: settings_main_4_bottom_en_light.png and settings_main_4_bottom_he_dark.png ('1 days before' -> '1 day before' / 'יום אחד לפני'). These were the only failures in verifyRoborazziDebug. settings_notifications_hours_before uses 3 hours, so it does not change.
- Tested commit 739017a (the branch with origin/master merged in, including TASK-57.30): assembleDebug, testDebugUnitTest (1022 tests), lintDebug and verifyRoborazziDebug all passed (BUILD SUCCESSFUL). The first full run had one unrelated timeout in DeviceTodayUpdatesTest.aDateChangeSignalAfterMidnightMovesToday (5 s, under load). It passed alone and in the full re-run.
- Lint: the PluralsCandidate warnings for these two strings are gone. Three others remain (events import/export counts); they are in backlog/handover/TASK-32.md.
- Emulator (Levana_Agent_Template_API_36_1, headless): Settings > Notifications with candle lighting in hours-before mode and holidays on. English: 1 hour before sunset / On the day; 2 hours / 1 day before; 3 hours / 2 days before. Hebrew (per-app locale he): שעה אחת לפני השקיעה / ביום עצמו; שעתיים לפני השקיעה / יום אחד לפני; 3 שעות לפני השקיעה / יומיים לפני. Evidence: /Users/daniel/.paseo/evidence/task-32/{en,he}_h{1,2,3}_d{0,1,2}.png plus the UI dumps (.txt).
- Store listing: no change (the Settings screen is not in the store screenshots).

2026-12-16 coordinator: handover draft filed as DRAFT-19 .

2026-12-16 coordinator: merged in 9bd1c46; local gate passed; CI on master passed (run 49769109416).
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
