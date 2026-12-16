---
id: DRAFT-44
title: >-
  Notification, widget and tile deep links replay after rotation, fold or
  process recreation
status: Draft
assignee: []
created_date: '2026-12-16T13:25:57Z'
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
