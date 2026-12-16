---
id: TASK-89
title: >-
  One place refreshes the device location, and a fix is stored only after a real
  move
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T19:22:39Z'
labels:
  - state-machine
  - location
  - notifications
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: device position, location fix or fallback city (review §4 M7). Extends draft-35.

Problem:
- The stored fix has no timestamp (`data/LocationService.kt:30-45`, `data/PreferencesRepository.kt:280-284`). "Fresh" and "unconfirmed" are one state.
- When fixes fail (indoors, location services off, timeout) or the user travels without opening the app, the old fix stays the device position indefinitely. It is re-zoned to the new zone (`PreferencesRepository.kt:150-158`) and used for every reminder's candle lighting and nightfall. The zone-mismatch notice catches only a mismatch of over 4 hours, and only in the app.
- A re-grant resurrects an old fix (draft-35).
- Every reading counts as a change (see the refresh-keys draft).
- Three places fetch and store fixes independently: `ui/navigation/AppStartupEffects.kt:67-82`, `ui/settings/LocationsSettingsScreen.kt:59-67` and `ui/walkthrough/WalkthroughViewModel.kt:116-120`.

Proposal:
- Store the fix with when it was taken. Model `DevicePosition` as `Fix(location, takenAt)` / `Fallback(zoneCity)` instead of `currentLocation` + `currentLocationIsFix`.
- One `LocationRefresher` singleton owns "refresh if due" and "refresh now (after a grant)"; the shell, Settings and the walkthrough call it.
- Store a new fix only when it moved materially (e.g. > 500 m) or its names changed.
- On a re-grant, treat the stored fix as unconfirmed until a new one arrives (draft-35).

Owner decision: a staleness rule for reminders, e.g. a fix older than N days whose solar offset no longer fits the device zone falls back to the zone city.

Tests to add:
- a failed fix keeps the old one, marked with its age;
- a same-place fix writes nothing;
- a re-grant without a new fix is unconfirmed;
- the three callers go through the refresher (Koin graph test);
- the staleness rule, if adopted, in `notifications/DeviceVsDisplayCityTest.kt` style.

Review: specs/reviews/2026-12-16-state-machines.md §4 M7, §5.1, §5.3.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The shell, Locations settings and the walkthrough use one shared location refresh; the duplicated fetch/permission/store code is gone
- [ ] #2 A new fix within about 500 m with the same names writes nothing (no preferences emission), so no Fasts refresh, alarm reconcile or widget redraw follows; a real move still updates
- [ ] #3 Gate passes; emulator check: reopening the app at the same mock location causes no re-post or widget redraw (logcat), moving the mock location updates the city
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope: (1) one shared function/singleton does fetch + permission check + store; the shell, Locations settings and the walkthrough call it instead of their own copies (keep the shell's 60 s throttle behaviour). (2) Store a new fix only if it moved more than about 500 m or its names changed, so location jitter stops triggering fast-notice refreshes, alarm reconciles and widget redraws (DRAFT-42, archived). Out of scope: a new DevicePosition type, fix timestamps, a staleness rule, re-grant handling (DRAFT-35 stays a draft).
<!-- SECTION:NOTES:END -->
