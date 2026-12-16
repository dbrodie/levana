---
id: TASK-88
title: >-
  Candle-lighting reminder mode as an enum; zman toggles edit the stored set
  atomically
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:58Z'
updated_date: '2026-12-16T21:09:41Z'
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
- [x] #1 An unknown stored mode reads as the default and still plans the candle-lighting alarm; stored strings are unchanged
- [x] #2 Two quick zman toggles keep both changes (test with a real DataStore)
- [x] #3 Gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Tests first: SettingsViewModel with a real DataStore, two ToggleZman intents back to back keep both (expect fail today); an unknown stored mode string reads as MORNING and plans the candle alarm.
2. enum CandleLightingNotifyMode { MORNING, HOURS_BEFORE } in domain/model, each carrying its stored string ("morning"/"hours_before"); parseCandleLightingNotifyMode(String?) defaults to MORNING, next to parseThemeMode. UserPreferences, SettingsState, the intent, the rebuilder settings and the save function use the enum; ReminderAlarmPlan's when becomes exhaustive (no else -> return null).
3. PreferencesRepository.toggleSelectedZman(name, enabled) edits the parsed set inside one dataStore.edit; replace saveSelectedZmanim if no other caller needs it.
4. Update tests that used the strings; gate + verifyRoborazziDebug; emulator check.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope as in the Proposal (it is already small): enum with a default when parsing (stored strings unchanged), and toggleSelectedZman inside one dataStore.edit.

Task agent, 2026-12-16. Tested commit 38fcbe9b.

Reproduced first: ZmanToggleTest (real DataStore, two ToggleZman intents back to back) failed on the unfixed code, expected [Netz hachama, Tzeit hakochavim, Alot hashachar] but was [Netz hachama, Tzeit hakochavim]; the first toggle was lost (/Users/daniel/.paseo/evidence/task-88/repro-before-fix.xml). Passes after the fix.

Change: enum CandleLightingNotifyMode { MORNING("morning"), HOURS_BEFORE("hours_before") } (domain/model), read by parseCandleLightingNotifyMode with a MORNING default beside parseThemeMode; the plan's when is exhaustive (the else -> no alarm branch is gone), as are the settings label and dialog. PreferencesRepository.toggleSelectedZman(name, enabled) edits the parsed set inside one dataStore.edit; it replaces saveSelectedZmanim (its only other caller, a test tearDown restoring a set that test never changes, dropped the line). Receivers untouched.

Tests: CandleLightingNotifyModeTest (each mode stored as its existing string; a stored "evening" reads as MORNING and plans the Friday 08:00 candle alarm); ZmanToggleTest; existing tests moved from strings to the enum.

Gate: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug all passed, BUILD SUCCESSFUL, no baselines changed (/Users/daniel/.paseo/evidence/task-88/gate.log).

Emulator (own headless Levana_Agent_Template_API_36_1, debug build of 38fcbe9b, Jerusalem): enabling candle lighting in morning mode set CANDLE_LIGHTING_ALARM for 2026-12-18 08:00; switching to Hours before replanned it to 14:20 (2 h before candle lighting); back to morning gave 08:00 again. The DataStore file held "hours_before" and then "morning" (stored strings unchanged). On Halachic times, three toggles sent back to back in one adb shell (Alot on, Shkia off, Sof zman Shema GRA on) all stuck in the stored set and on screen. No Levana crash in logcat. Evidence: alarms-*.txt, mode-dialog.png, hours-before.png, zman-toggles.png, zmanim-after-toggles.txt under /Users/daniel/.paseo/evidence/task-88/.
Limitations: the device taps may be slower than the preferences round trip, so the device check shows toggles stick but is not itself a reproduction of the race; the unit test is. An unknown stored mode was checked by unit test only, not on the device. The host was heavily loaded (load ~40), so System UI showed ANR dialogs and restarted once; not app related.

CI run 49902340475 passed on master (c7aa4db5e14bf9af510e0ea4e5ee3035e37a31ae).
<!-- SECTION:NOTES:END -->
