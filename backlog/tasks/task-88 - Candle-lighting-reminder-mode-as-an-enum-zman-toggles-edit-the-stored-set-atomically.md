---
id: TASK-88
title: >-
  Candle-lighting reminder mode as an enum; zman toggles edit the stored set
  atomically
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:58Z'
updated_date: '2026-12-16T20:17:27Z'
labels:
  - state-machine
  - notifications
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: settings values that feed the reminder machines (review §4 M1, §5.6).

Problem:
1. `candleLightingNotifyMode` is a free `String` (`domain/model/UserPreferences.kt:34`) compared as `"morning"`/`"hours_before"` in `notifications/ReminderAlarmPlan.kt:163,220-229` and `ui/settings/NotificationsSection.kt:140-144,155,169`. Any other stored value silently plans no candle-lighting alarm (`ReminderAlarmPlan.kt:228`).
2. `SettingsIntent.ToggleZman` reads the view model's copy of `selectedZmanim` and writes the whole set back (`ui/settings/SettingsViewModel.kt:101-105`). Two quick toggles before the preferences flow catches up lose the first.

Proposal: an enum `CandleLightingNotifyMode { MORNING, HOURS_BEFORE }`, parsed with a default like `parseThemeMode` (`data/PreferencesRepository.kt:542-543`), keeping the stored strings. `PreferencesRepository.toggleSelectedZman(name, enabled)` edits the set inside one `dataStore.edit`.

Tests to add: an unknown stored mode reads as MORNING and plans the alarm; two `ToggleZman` intents in a row keep both changes (`SettingsViewModel` test with a real DataStore).

Review: specs/reviews/2026-12-16-state-machines.md §4 M1, §5.6.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 An unknown stored mode reads as the default and still plans the candle-lighting alarm; stored strings are unchanged
- [ ] #2 Two quick zman toggles keep both changes (test with a real DataStore)
- [ ] #3 Gate passes
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope as in the Proposal (it is already small): enum with a default when parsing (stored strings unchanged), and toggleSelectedZman inside one dataStore.edit.
<!-- SECTION:NOTES:END -->
