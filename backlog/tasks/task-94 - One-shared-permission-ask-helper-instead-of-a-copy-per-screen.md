---
id: TASK-94
title: One shared permission-ask helper instead of a copy per screen
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:58Z'
updated_date: '2026-12-16T21:09:47Z'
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
- [ ] #1 The listed screens use one shared helper; the duplicated flag handling is gone and the net line count drops
- [ ] #2 Unit tests cover the blocked → system settings → granted → switch on round trip; all existing permission tests and screenshots unchanged; gate passes
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope: replace the per-screen copies of 'ask / denied / blocked / back from system settings' (notification switches, Locations, Events contacts, calendar selection, contact-birthday editor, walkthrough) with one shared helper, so invalid combinations of flags can't happen. Behaviour and screenshots unchanged. The result must be less code overall; if a screen's copy is already trivial, leave it.
<!-- SECTION:NOTES:END -->
