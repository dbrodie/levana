---
id: TASK-93
title: >-
  Deep links from notifications, widgets and the tile replay after rotation or
  recreation
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T20:06:26Z'
labels:
  - state-machine
  - bug
  - ui
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: deep-link consumption (review §4 M14).

Problem (hypothesis): `MainActivity.onCreate` reads `EXTRA_DATE_EPOCH_DAY` and `EXTRA_OPEN_ZMANIM` from the launching intent every time (`MainActivity.kt:41-45`). `LevanaStartupEffects` runs `LaunchedEffect(deepLinkEpochDay)`, which navigates to `CalendarRoute` with `popUpTo(0)`, then Zmanim, on every new composition (`ui/navigation/AppStartupEffects.kt:96-105`). After a rotation, a fold/unfold, a resize or process recreation of an activity opened from a notification, widget or tile, the restored back stack is replaced by the calendar on the old deep-linked day. For example, a user who moved on to Settings or an event editor loses their place. The calendar guards its own initial date with `initialDateShown` in `rememberSaveable` (`ui/calendar/CalendarScreen.kt:156-161`); navigation has no such guard. The walkthrough's deep-link check is unaffected (activity-scoped `started`).

Proposal: three explicit states, NoLink → Pending(day, openZmanim) → Consumed. Record Consumed in `ShellViewModel`'s `SavedStateHandle`, or remove the extras from `intent` once handled, so a recreation restores the back stack untouched. If `MainActivity` ever becomes `singleTop`, route `onNewIntent` through the same state.

Tests to add: a Robolectric test (in `ui/navigation/LevanaAppNavigationTest.kt` or `screenshots/FoldContinuityTest.kt` style) that opens with a notification deep link, navigates to Settings, recreates the activity and asserts Settings is still shown; the same after a simulated process death; the first-open behaviour stays as `deepLinkedZmanimGoesBackToTheCalendar` asserts.

Review: specs/reviews/2026-12-16-state-machines.md §4 M14, §5.4.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Reproduced (or shown not to happen, with evidence)
- [ ] #2 If reproduced: after opening from a deep link, navigating away and rotating or recreating the activity keeps the current screen; the first open still lands on the linked day; Robolectric test; gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Reproduce: Robolectric test (LevanaAppNavigationTest) opens with a notification deep link, navigates to Settings, recreates the activity (and simulates process death), asserts Settings is still shown; emulator before-evidence (widget/notification-style intent via adb am start, Settings, rotate).
2. Fix (smallest): in LevanaStartupEffects guard the deep-link navigation with a rememberSaveable 'handled' flag, like the calendar's initialDateShown and the existing askedForLocation; survives recreation and process death. Walkthrough (activity-scoped started) and CalendarScreen initialDate keep their own guards, so MainActivity's extras stay as they are (clearing them would let the walkthrough show after process death).
3. Tests green incl. deepLinkedZmanimGoesBackToTheCalendar; gate + verifyRoborazziDebug; emulator after-evidence.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope: reproduce first (open from a notification, go to Settings, rotate). If it reproduces: consume the link once (clear the intent extras or remember it in saved state). No new state types.
<!-- SECTION:NOTES:END -->
