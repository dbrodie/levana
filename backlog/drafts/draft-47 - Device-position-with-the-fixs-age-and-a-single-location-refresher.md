---
id: DRAFT-47
title: Device position with the fix's age and a single location refresher
status: Draft
assignee: []
created_date: '2026-12-16T13:25:57Z'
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
