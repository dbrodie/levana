---
id: TASK-57.17
title: Standard city picker with a worldwide offline city list
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T09:33:23Z'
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

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Plan (task agent, 2026-12-16). Owner decisions in the description are final; the choices below are mine.

**1. Picker behaviour (decision, after reviewing selection across the app).** PROJECT_SPEC: the selected city is chosen only in the drawer; adding a city never selects it. The drawer selects, Cities settings lists the current location and saved cities and offers Add city, the walkthrough's zmanim page offers Add city over the walkthrough. Simplest consistent behaviour: the picker only *adds*. Empty query: just the focused search bar (keyboard up), no list. Tapping a result saves it (not selected) and closes, as today. A result that is already saved is marked "Saved"; tapping it closes without a duplicate. So PROJECT_SPEC does not change. Same composable from Cities settings (reached from the drawer's Manage cities) and the walkthrough layer.

**2. Data pipeline.** `scripts/geonames/build_city_data.py` (stdlib only) reads the pinned GeoNames download (cities5000.zip, IL.zip, admin1CodesASCII.txt, alternateNamesV2.zip; SHA-256 in `scripts/geonames/sources.sha256`, download 2026-12-16) plus `hebrew_overrides.tsv`, verifies the hashes and writes `app/src/main/assets/geonames/`. Deterministic (same input → byte-identical output). `scripts/geonames/README.md` documents format and refresh. The build never runs it. Places: cities5000 + IL feature class P, minus PPLQ/PPLW/PPLH/PPLCH (71,715 places). Assets:
- `places.txt`: column-wise (one line per column, tab-separated), places sorted by country/admin1/id; ids and lat/lon (thousandths of a degree, ≤111 m) delta-encoded; English name, country, admin1, zone, population, extra search keys. ~1.3 MB in the APK (deflate); a row-wise TSV was 2.7 MB.
- `hebrew.tsv` (id → Hebrew), `regions.tsv` (country.admin1 → English, Hebrew), `zones.tsv` (per zone its most populous non-section place, full record, for the fallback without loading the big table).
- English name: GeoNames' preferred English name if any (New York, Cologne, Mevaseret Zion), else its name. Hebrew: preferred 'he' name, else other 'he' names (Israel: also untagged Hebrew-script names), no niqqud/direction marks, quote marks → geresh/gershayim, then the override table.
- Elevation is **not bundled**: KosherJava 2.5's ZmanimCalendar uses sea level unless useElevation is set (it isn't), and every app zman uses sea-level sunrise/sunset; the only elevation use is Tisha B'Av's start (`prevCzc.sunset`), which DRAFT-8 reports as an inconsistency. New cities get elevation 0; saved cities and GPS fixes keep theirs.
- Override table (`hebrew_overrides.tsv`, GeoNames id → Hebrew): only where GeoNames differs from or lacks the old canonical spelling of a formerly featured city (Tel Aviv, Los Angeles, Washington D.C., Phoenix, Passaic, Teaneck, Geneva, Santiago).

**3. Search.** `CityNormalizer` (Kotlin) = the script's `normalize`: NFKD, drop combining marks (accents, niqqud), lower case, fold ß/ø/ł/…, drop apostrophes/geresh/quotes (Ra'anana = Raanana), other punctuation → one space. One shared fixture `scripts/geonames/testdata/normalize_cases.tsv` is checked by both the Python and the Kotlin tests. `CityIndex` loads the asset on Dispatchers.Default (cached in CityRepository behind a SoftReference); each place gets one key string of its normalized English name, Hebrew name and extra keys (ASCII name, English alternates, up to 6 Latin variants such as Bene Beraq, other Hebrew names). Match tiers: exact key, key prefix, word prefix inside a key; ties: primary name before alternate, then population, then name; at most 50 results. The ViewModel searches with collectLatest on Default, so typing never blocks the main thread and stale searches are cancelled. Results show the name in the app language and "Region, Country" (region from regions.tsv, country from Locale.getDisplayCountry in the app language).

**4. What replaces cities.json and place_names.xml** (grep: CityRepository, PlaceNames, ui/PlaceName.kt placeName(), drawer, Cities settings, picker, day detail, agenda, zmanim, Today/Zmanim widgets, walkthrough illustration, TerminologyTest, SPELLINGS.md, ARCHITECTURE_SPEC.md):
- Location gains `geonameId`, `countryCode`, `regionCode` (stored, optional; old JSON decodes unchanged) and a read-time `region`.
- PreferencesRepository localizes names on read, as TASK-44 does for the fix: saved cities and the fallback city get `name`/`country`/`region` in the app language (re-read on locale change). Stored JSON is never rewritten. So the drawer, zmanim, day panel, agenda clock label and widgets show localized names with no per-screen lookup; `placeName()`/`PlaceNames` are deleted.
- Saved cities from before this task (no geonameId): a frozen compatibility map (old English name → GeoNames id, old country name → ISO code) in `LegacyCities.kt` gives their Hebrew and country names; their stored name, coordinates, elevation and zone are untouched. Five Towns has no GeoNames place: shown under its stored English name.
- Walkthrough illustration's sample "Jerusalem": a walkthrough string resource.
- `CityRepository.defaultForTimeZone` reads zones.tsv; `fallbackCity` keeps its rules (same zone id, same rules, nearest offset; ties: not Israel, then west of the device, then population).

**5. No permission (TASK-57.34).** PreferencesRepository takes a `hasLocationPermission` check: without permission the stored fix is ignored and the current location is the time-zone city (currentLocationIsFix false), so drawer, zmanim, widgets, notifications and Cities agree. A `locationPermissionChanged()` trigger re-reads preferences when the app sees the permission change (Cities resume, walkthrough, startup); revoking in system settings restarts the process anyway. UserPreferences gets `locationPermission` so Cities can tell "granted, no fix yet" from "no permission".

**6. Cities settings (L1).** Current-location row shows its state: confirmed fix (GPS icon, "From your device's location"), granted without a fix ("Finding your location · using your time zone's city for now"), no permission (existing "Based on your time zone. Tap to allow location access." / blocked variant). The selected city (current location or a saved city) carries a "Selected" badge, mirroring the drawer, with a note that the city is chosen in the menu. Saved rows show "Region, Country".

**7. Attribution.** About gets a "City data" row (GeoNames, CC BY 4.0, link to geonames.org); THIRD_PARTY_NOTICES.md gets a GeoNames section via generate_third_party_notices.py.

**8. Figma first** on page "TASK-57.17 — City picker": picker (typing, results with Region/Country and a Saved row, no match), Cities settings (fix / no fix yet / no permission, Selected badge), light, dark, Hebrew; from existing components.

**9. Tests.** Python unittest for the generator on a fixed sample (`testdata/`): byte-identical output across runs and against a checked-in expected output, exclusions, Hebrew choice, overrides. Kotlin: normalizer vs the shared fixture; search ranking (accents, case, punctuation, Bnei Brak/Bene Beraq, Hebrew, exact before prefix, population, same-named cities with different regions, no match); Region/Country display in English and Hebrew; asset invariants (every zone id parses, every override applied, Jerusalem's Hebrew); time-zone fallback (same zone, alias rules, nearest offset, never Israel for a foreign device, most populous); no-permission rule; upgrade test: an old saved-locations JSON reads back with identical coordinates/elevation/zone and Hebrew display; picker ViewModel (saved marking, no duplicates). Roborazzi: picker and Cities settings, English light and Hebrew dark. Emulator: English and Hebrew searches (large city, small yishuv, same-named cities, no match), permission revoke/re-grant, walkthrough city page, keystroke timing, APK size before/after.
<!-- SECTION:PLAN:END -->
