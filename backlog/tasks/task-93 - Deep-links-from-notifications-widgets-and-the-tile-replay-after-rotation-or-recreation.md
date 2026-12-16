---
id: TASK-93
title: >-
  Deep links from notifications, widgets and the tile replay after rotation or
  recreation
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T20:42:26Z'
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
- [x] #1 Reproduced (or shown not to happen, with evidence)
- [x] #2 If reproduced: after opening from a deep link, navigating away and rotating or recreating the activity keeps the current screen; the first open still lands on the linked day; Robolectric test; gate passes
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

Agent, 2026-12-16. Tested commit 4d1eccd0.
Reproduced:
- Robolectric (new tests in LevanaAppNavigationTest, before the fix): deepLinkIsNotReplayedOnRecreation failed (Settings replaced by the calendar after recreate()); deepLinkIsNotReplayedAfterProcessDeath crashed with IllegalStateException 'You must call setGraph() before calling getGraph()' (the replayed navigate ran before NavHost set its graph). So after process death the old code crashed rather than just losing the user's place. Report: /Users/daniel/.paseo/evidence/task-93/robolectric-before.xml
- Emulator (Levana_Agent_Template_API_36_1, before.apk = master code): Quick Settings tile (cmd statusbar click-tile, a real PendingIntent deep link) -> calendar on today -> drawer -> Settings -> rotate to landscape -> calendar shown again (before-1-tile-opened.png, before-2-settings.png, before-3-rotated.png/.xml).
Fix: AppStartupEffects.kt guards the deep-link navigation with a rememberSaveable deepLinkHandled flag (same pattern as askedForLocation and the calendar's initialDateShown). No new types; MainActivity unchanged, so the walkthrough still sees the deep link after process death and stays hidden.
Verified:
- Robolectric: both new tests pass; deepLinkedZmanimGoesBackToTheCalendar (first open lands on the linked day's Zmanim, back to calendar), WalkthroughLaunchTest and FoldContinuityTest pass.
- Emulator (after.apk = 4d1eccd0): tile -> calendar on today -> Settings -> rotate -> Settings kept, no crash (after-1-tile-opened.png, after-2-settings.png, after-3-rotated.png/.xml).
- Gate: assembleDebug, testDebugUnitTest (1141 tests, 0 failures), lintDebug, verifyRoborazziDebug all pass (gate.log).
Limitations: process death was not checked on the emulator. The host was heavily loaded (load avg ~20-28, System UI ANRs), am kill worked, but Recents showed no items and the launcher relaunch started a new task, so the killed task could not be restored reliably. Robolectric's restoreAfterProcessDeath covers it. Widget and notification links take the same code path as the tile (EXTRA_DATE_EPOCH_DAY into MainActivity) and were not separately exercised on the device.
Evidence: /Users/daniel/.paseo/evidence/task-93/ (screenshots, UI XML, robolectric-before.xml, gate.log, before.apk, after.apk). No handover findings.

CI run 49898392799 passed on master (0c9b1256).
<!-- SECTION:NOTES:END -->
