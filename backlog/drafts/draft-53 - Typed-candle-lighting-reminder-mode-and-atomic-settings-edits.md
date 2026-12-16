---
id: DRAFT-53
title: Typed candle-lighting reminder mode and atomic settings edits
status: Draft
assignee: []
created_date: '2026-12-16T13:25:58Z'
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
