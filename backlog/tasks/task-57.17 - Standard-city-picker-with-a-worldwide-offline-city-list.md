---
id: TASK-57.17
title: Standard city picker with a worldwide offline city list
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T09:32:18Z'
labels:
  - design-review
dependencies: []
references:
  - specs/reviews/2026-11-01-figma-design-review.md
parent_task_id: TASK-57
priority: low
type: feature
ordinal: 87000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner direction (2026-12-16): choosing a city should be standard and familiar, not innovative. Users are not geodesists; it should just work. Follow the common Android pattern (Google Clock 'Add city', weather apps): search first, a list of results, no map. This replaces the design-review suggestion (L2) to show coordinates, elevation and time zone and to add a custom-coordinates entry: none of that is shown or offered.

Today: the picker is a search field over a flat list of 79 bundled cities (assets/cities.json: name, country, lat, lon, elev, tz; Hebrew names as string resources in place_names.xml with bilingual search from TASK-57.1). Most towns cannot be found.

Picker design (standard pattern):
- Full-screen search: a search bar at the top, focused with the keyboard up when the picker opens.
- No 'Use current location' row in the picker (owner decision, 2026-12-16): the current location is handled by the drawer and Cities settings, not the picker. No 'Popular' or suggested list either. What an empty query shows and what tapping a row does is decided by the task agent after reviewing selection across the app (drawer selection, Cities settings, walkthrough city page, PROJECT_SPEC), choosing the simplest consistent behaviour; recorded in the task.
- Results as you type: city name, and 'Region, Country' underneath to tell same-named places apart (e.g. Springfield, Illinois vs Missouri). Ranked by match quality, then population. Case-, accent- and punctuation-insensitive, matching ASCII names and common alternate spellings (e.g. Bnei Brak / Bene Beraq), and Hebrew names where the data has them.
- No match: a message in the Agenda search's style ('No cities match "…"'). This covers TASK-57.33 (folded in and archived).
- No map, no coordinates, no elevation, no time zone, no custom location in the UI.
- One picker everywhere (owner decision, 2026-12-16): Cities settings 'Add city', the drawer's 'Manage cities' path and the walkthrough's city page all open this same picker, unchanged.

City data (owner decisions, 2026-12-16): GeoNames is the only city source; the hand-curated cities.json (79 cities) and its per-city Hebrew string resources are retired. KosherJava has no city list of its own (only GeoLocation, which takes coordinates, elevation and time zone), so a gazetteer is needed either way.
- Sources, all GeoNames (CC BY 4.0), nothing else: the cities5000 set worldwide (every place with 5,000+ people, about 50k entries) plus every populated place (feature class P) in Israel's country file (IL), so small yishuvim and communities are included (owner decision, 2026-12-16). Both come from the same GeoNames dump with the same fields and licence; no other gazetteer is used (JewishGen was considered and rejected: historical communities only, all rights reserved).
- Keep name, ASCII name, a small set of alternate names, region (admin1) name, country code, lat, lon, elevation (dem), time zone and population. Elevation and time zone stay internal for zmanim only. Before bundling elevation, check how the app actually uses it (TASK-69's DRAFT-8 found most zmanim use sea level); if nothing needs it, leave it out of the asset and record why.
- Hebrew: city names from GeoNames' Hebrew alternate names where they exist (mostly larger cities); others display and search in Latin script, also in the Hebrew UI. Country names come from the platform (Locale.getDisplayCountry in the app language), not string resources. A small override table, keyed by GeoNames id, keeps the canonical Hebrew spellings from specs/TERMINOLOGY.md where GeoNames differs or has none for a city the app featured before; it is the only hand-maintained data.
- The time-zone fallback (CityRepository.defaultForTimeZone, used before a location fix) picks the most populous GeoNames city in the device's zone, keeping today's rules (same zone id, then same rules, then nearest offset, never Israel for a foreign device).
- Coordinates and elevation for a newly picked city come from GeoNames and can differ slightly from the old curated values (e.g. Jerusalem 754 m); saved cities keep what they stored. Record the differences for the formerly curated cities and their effect on sunrise/sunset in the task notes.
- Committed, reproducible asset: a checked-in script turns a pinned GeoNames download (plus the override table) into the asset; the build never downloads data (F-Droid reproducible builds, TASK-53). Document how to refresh it. Keep the APK size increase to roughly 2 MB (the Israel file adds little); record the actual figure.
- Search runs off the main thread and stays responsive on a mid-range phone (measure a keystroke on the emulator and record it).
- Attribution to GeoNames in About / open-source licences.

Existing data: saved cities keep their stored coordinates, elevation and zone (they are stored in preferences, not looked up by name), so no migration should be needed; verify an upgrade keeps them.

Cities settings (finding L1, kept): make it clear whether the current location is a confirmed GPS fix or the time-zone fallback, and which city is the selected one, consistent with the drawer, where selection happens.

No permission, no fix (folded in from TASK-57.34, owner decision 2026-12-16): when location permission is not granted, the stored GPS fix is ignored and the current location is the time-zone fallback city, which is what the Cities row's subtitle already says. Apply it once where the current location is read (PreferencesRepository), so the drawer, zmanim, widgets, notifications and Cities all agree; granting permission again gets a fresh fix. No 'last known location' state. Also design the 'permission granted, no fix yet' state of the Cities row (today it shows the time-zone city with no subtitle). Evidence of the original bug: /Users/daniel/.paseo/evidence/task-57.23/55-cities-location-revoked.png, 28-cities-after-grant.png.

Design first in Figma per specs/FIGMA.md on a task page (light, dark, Hebrew); sample data need not be calendar-accurate. Related: TASK-44 (current-location naming), TASK-41 (per-widget cities), TASK-57.33 and TASK-57.34 (both folded in).

Findings for context (specs/reviews/2026-11-01-figma-design-review.md): L1 (Medium) Cities settings, fallback city looks like a success state and the selected city is not shown; L2 (Medium) city picker is a flat list without grouping or a way to find places outside the bundled list.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Search is accent- and case-insensitive, matches common alternate spellings and Hebrew names, and stays responsive (keystroke time measured on the emulator)
- [ ] #2 Cities settings make clear whether the current location is confirmed or a fallback, and which city is selected
- [ ] #3 Existing saved cities survive an upgrade unchanged; verified on an emulator in English and Hebrew
- [ ] #4 GeoNames is the only city source (cities5000 worldwide plus every populated place in Israel), bundled offline from a checked-in reproducible script; cities.json and per-city Hebrew strings retired; Hebrew from GeoNames plus a small override table; time-zone fallback uses GeoNames; APK size increase recorded; GeoNames attributed
- [ ] #5 Without location permission the stored fix is ignored and the time-zone city is used everywhere, so the Cities row's name and subtitle agree; the 'granted, no fix yet' state is designed (folds in TASK-57.34)
- [ ] #6 The city picker follows the standard search-first pattern: search bar, 'Region, Country' results, a no-match message, no 'Use current location' row and no popular list; tap behaviour consistent with selection elsewhere in the app and recorded; the same picker from Cities settings, the drawer and the walkthrough; no map, coordinates, elevation, time zone or custom location in the UI
<!-- AC:END -->
