---
id: TASK-94
title: One shared permission-ask helper instead of a copy per screen
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:58Z'
updated_date: '2026-12-16T21:29:18Z'
labels:
  - state-machine
  - ui
  - accessibility
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machines: notification permission and switches, other permission asks (review §4 M5, M6, §3 X2).

Problem: "asked, denied, permanently denied, in system settings, back" is re-implemented per screen.
- Notifications: three Compose-local variables (`pendingSwitchName`, `blockedSwitchName`, `inSystemSettings`) plus `PermissionRequester.blocked` (`ui/settings/NotificationsSection.kt:54-104`, `ui/PermissionSettings.kt:98-118`).
- Location: `ui/settings/LocationsSettingsScreen.kt:58-73`.
- Contacts: `ui/events/EventsScreen.kt:113-118`.
- The walkthrough: `blockedPermissions` in the UI and `PermissionStatus` in the view model (`ui/walkthrough/WalkthroughScreen.kt:72-84`, `WalkthroughViewModel.kt:124-131`).

Invalid combinations are representable (e.g. `inSystemSettings` with no pending switch), and the flows can only be tested through Compose. `blocked` is never reset except by a later request.

Proposal: a pure `PermissionAsk` reducer.
- States: `Idle`, `Requesting(target)`, `Blocked(target)` (dialog), `InSystemSettings(target)`.
- Events: `Ask(target, granted, blocked)`, `Result(grants, permanentlyDenied)`, `OpenSettings`, `Cancel`, `Resumed(granted)`.
- Effects: `TurnOn(target)` / nothing.

Each screen keeps only its launcher and maps `TurnOn` to its intent. The walkthrough gains a `BLOCKED` `PermissionStatus` instead of the UI-held set. Behaviour stays the same.

Tests to add: reducer tests for every transition, including the full blocked → system settings → granted → switch turned on round trip, which today is only covered in pieces (`ui/settings/NotificationSwitchTest.kt`, `ui/PermissionSettingsTest.kt`). Existing screenshots must not change.

Review: specs/reviews/2026-12-16-state-machines.md §4 M5, M6, §3 X2.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The listed screens use one shared helper; the duplicated flag handling is gone and the net line count drops
- [x] #2 Unit tests cover the blocked → system settings → granted → switch on round trip; all existing permission tests and screenshots unchanged; gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Move the 'turn a switch on once the permission allows it' flow into PermissionRequester (ui/PermissionSettings.kt): one saveable PermissionAsk(target, step = REQUESTING | BLOCKED | IN_SETTINGS) instead of the per-screen pendingSwitchName / blockedSwitchName / inSystemSettings / showBlocked flags; turnOn(target), the blocked dialog's open-settings/cancel, the launcher result and the on-resume check live there once. One shared NotificationsBlockedDialog.
2. NotificationsSection and EventReminderSection keep only their launcher call and map the granted target to their intent; drop onBlocked.
3. Walkthrough: one PermissionRequester per WalkthroughPermission (blocked state from the requester) instead of its own launcher, pending permission and blocked set.
4. Leave Locations, Events contacts, calendar selection and the contact-birthday editor: they already only call rememberPermissionRequester + request()/blocked with no flags of their own.
5. Plain JVM tests of PermissionRequester for every transition incl. blocked -> system settings -> granted -> switch on; existing tests unchanged.
Line count to report: main files PermissionSettings.kt, NotificationsSection.kt, NotificationSwitch.kt, EventReminderSection.kt, WalkthroughScreen.kt, FeatureScreen.kt: before 1169 lines (at c7aa4db5).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit 6a69d9ce (claude, 2026-12-16).

Change: PermissionRequester (ui/PermissionSettings.kt) now owns the 'turn a switch on once the permission allows it' flow: one saveable PermissionAsk(target, step = REQUESTING | BLOCKED | IN_SETTINGS) replaces NotificationsSection's pendingSwitchName / blockedSwitchName / inSystemSettings and EventReminderSection's showBlocked / inSystemSettings, so no step can be pending without its switch. turnOn(target), the launcher result, the blocked dialog (shared NotificationsBlockedDialog, was copied in both screens) and the on-resume check live in the helper once; onBlocked is gone. The walkthrough uses one PermissionRequester per WalkthroughPermission instead of its own launcher, pending permission and blocked set (isGranted = WalkthroughPermission::isGranted keeps its any/all rule).
Left alone (already trivial: rememberPermissionRequester + request()/blocked, no flags of their own): Locations, Events contacts, calendar selection, contact-birthday editor.
Not done: the walkthrough BLOCKED PermissionStatus from the old proposal (owner scope superseded it; blocked comes from the requesters). Behaviour change: none intended; 'blocked never reset after a later grant' (review M5) was not reproduced or touched.

Line count (main: PermissionSettings.kt, NotificationsSection.kt, NotificationSwitch.kt, EventReminderSection.kt, WalkthroughScreen.kt, FeatureScreen.kt): 1169 before -> 1145 after (-24). Diff over main sources: +119 / -143. New test PermissionRequesterTest.kt: 132 lines.

Tests: new plain JVM PermissionRequesterTest (8): already granted, granted in system dialog, denied, blocked -> system settings -> granted -> switch on round trip, back from settings without grant, cancel, resume during the system dialog ignored, plain request() opens settings once blocked. Existing tests unchanged.
Gate: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug - BUILD SUCCESSFUL; no screenshot file changed (git status clean for screenshots).

Emulator (Levana_Agent_Template_API_36_1, API 36.1, own headless session; evidence /Users/daniel/.paseo/evidence/task-94/):
- Walkthrough notifications: deny -> 'Not allowed'; deny again -> button 'Open settings'; opens AppNotificationSettingsActivity; allowed there, Back -> 'Notifications allowed' (wt_notif_*.png).
- Walkthrough location: deny twice -> 'Open settings'; app details -> Permissions -> Location -> While using the app; Back -> 'Location allowed' (wt_loc_*.png).
- Settings notifications: Fasts on -> system dialog, deny -> stays off; Holidays on -> deny -> blocked dialog; Cancel closes it; Fasts on while blocked -> blocked dialog with no system prompt -> Open settings -> allow -> Back: Fasts on, Holidays off (settings_notif_*.png).
- Settings Cities: deny twice -> 'Tap to allow location access in system settings'; tap opens app details; allow -> Back: fix used, row shows 'From your device's location' (locations_*.png; the time-zone mismatch dialog is the app's existing warning: emulator in California, zone Jerusalem).
- Event editor reminder: off, then on with two denials -> blocked dialog -> Open settings -> allow -> Back: reminder on (event_reminder_*.png).
No crash in logcat. Limitation: permission grants made through the Settings UI by adb taps; rotation while in system settings not tried on device.

CI run 49908249493 passed on master (c582109e722d0f221d44dfa0d7eca831b6f55b16).
<!-- SECTION:NOTES:END -->
