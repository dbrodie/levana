---
id: DRAFT-54
title: Selected city as a type; never overwrite an unreadable saved-cities value
status: Draft
assignee: []
created_date: '2026-12-16T13:25:58Z'
labels:
  - state-machine
  - location
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: selected city (review §4 M8).

Problem:
- `activeLocationId: String?` can dangle: `setActiveLocation` does not validate (`data/PreferencesRepository.kt:270-278`), and an id survives a failed decode. `displayCity` hides it (`domain/model/UserPreferences.kt:55-56`), and the drawer then marks the current location as selected (`ui/navigation/AppDrawer.kt:161`).
- `decodeSavedLocations` returns an empty list when the stored JSON cannot be decoded (`PreferencesRepository.kt:245-248`). The next `addSavedLocation` or `removeSavedLocation` (`:251-267`) writes `[] + new` over it, and every saved city is lost without a trace.

Proposal: `sealed interface SelectedCity { CurrentLocation; Saved(id) }`, resolved in one place that clears a dangling id. Saved-city edits refuse to write over an undecodable value; keep the raw value, log it and leave the list read-only until it can be read.

Tests to add: removing the *active* city falls back to the current location; a dangling id is cleared and the current location is selected; adding a city to an undecodable store leaves the stored value untouched.

Review: specs/reviews/2026-12-16-state-machines.md §4 M8.
<!-- SECTION:DESCRIPTION:END -->
