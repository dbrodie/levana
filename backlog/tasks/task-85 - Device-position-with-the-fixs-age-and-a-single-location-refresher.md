---
id: TASK-85
title: Device position with the fix's age and a single location refresher
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T19:13:29Z'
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
- [ ] #1 The device position is an explicit type with the fix's time and zone (fix vs zone-city fallback) instead of currentLocation + currentLocationIsFix; existing stored values migrate without losing the user's fix
- [ ] #2 One LocationRefresher owns 'refresh if due' and 'refresh now'; the shell, Locations settings and the walkthrough all go through it; a new fix is stored only if it moved more than about 500 m or its names changed
- [ ] #3 A fix taken in another time zone than the device's current one is not used for times or reminders; the zone city is used until a new fix arrives; a failed fix keeps the old one with its age
- [ ] #4 After location permission is granted again, the old fix is not shown as current until a new fix arrives (DRAFT-35)
- [ ] #5 Tests: failed fix keeps the old one; same-place fix writes nothing; zone change falls back; re-grant unconfirmed; the three callers use the refresher; gate passes; emulator check of travel (zone change) and re-grant
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16: promoted from DRAFT-47 ('do it'). DRAFT-35 (re-grant shows the old fix) folded in and archived. Owner guidance for this work: no perfectionism.
Staleness rule (coordinator default, owner may change at review): a stored fix is used only while the device is still in the time zone the fix was taken in. When the device zone changes (travel) the position falls back to the zone city until a new fix arrives; no age-based expiry otherwise (the age is stored and available, e.g. for the UI). After a re-grant, the stored fix is unconfirmed until a new fix arrives (DRAFT-35). Out of scope: DRAFT-42's refresh keys beyond what 'store only on a material move' already fixes.
<!-- SECTION:NOTES:END -->
