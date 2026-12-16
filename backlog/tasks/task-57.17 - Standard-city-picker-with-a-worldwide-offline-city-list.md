---
id: TASK-57.17
title: Standard city picker with a worldwide offline city list
status: Done
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T12:22:38Z'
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
- [x] #1 Search is accent- and case-insensitive, matches common alternate spellings and Hebrew names, and stays responsive (keystroke time measured on the emulator)
- [x] #2 Cities settings make clear whether the current location is confirmed or a fallback, and which city is selected
- [x] #3 Existing saved cities survive an upgrade unchanged; verified on an emulator in English and Hebrew
- [x] #4 GeoNames is the only city source (cities5000 worldwide plus every populated place in Israel), bundled offline from a checked-in reproducible script; cities.json and per-city Hebrew strings retired; Hebrew from GeoNames plus a small override table; time-zone fallback uses GeoNames; APK size increase recorded; GeoNames attributed
- [x] #5 Without location permission the stored fix is ignored and the time-zone city is used everywhere, so the Cities row's name and subtitle agree; the 'granted, no fix yet' state is designed (folds in TASK-57.34)
- [x] #6 The city picker follows the standard search-first pattern: search bar, 'Region, Country' results, a no-match message, no 'Use current location' row and no popular list; tap behaviour consistent with selection elsewhere in the app and recorded; the same picker from Cities settings, the drawer and the walkthrough; no map, coordinates, elevation, time zone or custom location in the UI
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implementation notes (task agent, 2026-12-16)

**Tested commit:** 5bca9bf (branch task-57.17-city-picker) for everything below except the Judea and Samaria and Jerusalem section, which was tested on 923f087. `set -a && . ./.env && set +a && ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:verifyRoborazziDebug` then `./gradlew :app:lintDebug` (run separately: lint in the same invocation as the unit tests crashed once in KSP with a file race): both BUILD SUCCESSFUL; 1025 unit tests, 0 failures (8 skipped: the opt-in store screenshots); Roborazzi verify passed. Python: `python3 -I scripts/geonames/test_build_city_data.py` OK (byte-identical output twice, matches testdata/expected; shared normalizer fixture).

**Merged tested commit: ae66295** (origin/master 8ba1cc3 merged in two steps: 035d1fa merged 58be2b6, 81 master commits including TASK-57.19's colour scheme, into the branch at c4bb088; ae66295 added TASK-77's lint ordering in app/build.gradle.kts, which landed meanwhile). On ae66295 the full gate below passed again (BUILD SUCCESSFUL; lint re-ran clean, unit tests and Roborazzi verify were up to date with the same inputs, 1095 tests, 0 failures, 8 skipped). Generator tests: 16 OK. On 035d1fa: `set -a && . ./.env && set +a && ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` in one invocation: BUILD SUCCESSFUL, 1095 unit tests, 0 failures, 8 skipped; lint passed (no KSP crash this time); Roborazzi verify passed. Generator tests: 16 OK.
- Conflicts: `.gitignore` took master's (the `__pycache__`/`*.pyc` block); `SettingsScreenshotTest.kt` kept both import sets; this task file kept the branch's notes and checked ACs (master's description/AC edits were already in it).
- Baselines: not taken from either side; re-recorded with `recordRoborazziDebug` on the merged tree. Against origin/master exactly 20 PNGs differ, all this task's screens in the new colours: modified settings_about, settings_city_picker, settings_locations, settings_locations_empty, settings_locations_no_permission and settings_locations_permission_blocked; added settings_city_picker_no_match, _results, _saved and settings_locations_no_fix (each light and dark). Nothing else differs; none deleted.
- Contrast (TASK-57.19 rules): the picker, Cities settings and search bar use no alpha-faded text. The picker card and rows are onSurfaceVariant on surfaceContainerLow, subtitles onSurfaceVariant, and the "Selected city" overline primary on the settings card (surfaceContainerLow), like master's settings group headers. ThemeContrastTest gained that pair ("primary on surfaceContainerLow (settings cards)", 4.5:1), and it passes in every scheme.

**What changed against the plan**
- Picker: as planned. It only adds cities. An empty query shows a one-line prompt ("Type a city or town, in English or Hebrew"). Tapping a result saves it unselected and closes. A saved result shows "Saved" and closes without a duplicate. PROJECT_SPEC is unchanged (selection stays in the drawer).
- Cities settings: the selected city carries a "Selected city" overline (labelMedium, primary) rather than a badge, matching the drawer's label. A note under the saved cities reads "Choose the selected city in the menu." The current-location row has three states:
  - GPS icon + "From your device's location";
  - no-fix icon + "Looking for your location. Until then, based on your time zone." (granted, no fix yet); Roborazzi `settings_locations_no_fix`, as the state cannot be held on the emulator);
  - location-off icon + the existing permission texts.
- No-permission rule (TASK-57.34): PreferencesRepository checks the permission on every read of the current location, so drawer, zmanim, widgets, notifications and Cities agree. No separate "permission changed" trigger was needed: revoking in system settings restarts the process, and granting writes a new fix, which re-emits.
- Startup: parsing all 371 zone ids for the fallback city made each preferences read take 250–350 ms (up to 639 skipped frames at launch). Fixed: the zone is matched by name first, the parsed zones are loaded lazily, and `CityRepository.warmUp()` runs on a background thread at app start. Preferences reads now take 0–1 ms, and launches show no skipped-frame warnings (base build: 43–73).
- Search: one concatenated key string per table, scanned once per query. Ranking is: exact < prefix < word prefix, then +2 when the match is on an alternate spelling, then population. Matching on a former or alternate name therefore ranks two steps below a match on a real name (Jerusalem no longer ranks El Rio, whose former name it is, second).
- Hebrew overrides: also correct clear GeoNames typos (Mevo Beitar, whose preferred GeoNames Hebrew name is "מבוא ניתר"; West Springfield, MA, named "ספרינגפילד"; the old spellings stay searchable), and two apostrophes become gershayim (כפר חב״ד).

**Measurements**
- APK size (release, unsigned): base d605806 5,744,758 bytes → branch 7,114,630 bytes = +1,369,872 bytes (+1.31 MiB), within the ~2 MB budget. After the Judea and Samaria and Jerusalem fixes (923f087): 7,117,238 bytes = +1,372,480 bytes (+1.31 MiB; +2,608 bytes for the fixes). Asset sizes compressed in the APK: places.txt 1.30 MB, hebrew.tsv 48 KB, regions.tsv 42 KB, zones.tsv 11 KB.
- Keystroke search time (release build on the emulator, CityRepository timing per query, typing and deleting "Jerusalem", "Beitar", "Springfield" key by key): median 22 ms, p90 97 ms, max 287 ms. It runs on Dispatchers.Default via mapLatest, so the main thread is never blocked. The debug build is about 3× slower. The first search after launch also loads the table (≈0.5 s, off the main thread).
- Data: 71,895 places, 5,799 Hebrew names, 3,743 regions, 371 zones (GeoNames download 2026-12-16, SHA-256 pinned; 71,715 / 5,678 before the Judea and Samaria fix).
- Formerly curated cities vs GeoNames (`curated-cities-vs-geonames.tsv`): most within 1–3 km. The largest sunrise/sunset shift from longitude is Tokyo, 10 s (4.1 km), then Singapore, 7 s (7.7 km); the largest distance is Bogotá, 11.3 km (2 s). Saved cities keep their stored coordinates, elevation and zone (SavedCitiesUpgradeTest, and the emulator upgrade below).
- Elevation is not bundled. Every zman the app shows uses sea level (KosherJava `useElevation` off). The only elevation use is the Tisha B'Av start (DRAFT-8). New cities get elevation 0; saved cities and fixes keep theirs, so after this task DRAFT-8's inconsistency only affects legacy saved cities and GPS fixes.

**Upgrade (AC #3), emulator:**
- Base build d605806, fresh data: saved Bnei Brak, Lakewood and Five Towns with the old picker and selected Bnei Brak (6:34 AM / 4:38 PM).
- Installed the abb12d9 debug build over it (5bca9bf only adds a screenshot test) with `install -r`. The DataStore file `user_preferences.preferences_pb` was byte-identical before the upgrade, after the first launch, and after switching to Hebrew (`upgrade/prefs-*.pb`). Bnei Brak stayed selected with the same times.
- Cities in English: "Bnei Brak / Tel Aviv, Israel", "Lakewood / New Jersey, United States", "Five Towns / United States". In Hebrew: בני ברק / תל אביב, ישראל; לייקווד / ניו ג׳רזי, ארצות הברית; Five Towns / ארצות הברית.
- Evidence: `upgrade/up-04…09`.
- In the first upgrade run the crash buffer held one line mentioning the app. It was not read before that emulator was stopped; the base build had been launched while the emulator was still finishing first boot. A complete repeat of the same steps on a fresh emulator showed an empty crash buffer at every step.

**Emulator verification** (own headless emulator, API 36.1, device zone Asia/Jerusalem; debug build of 5d199bf, then 5721825 for the Hebrew run). Evidence: `/Users/daniel/.paseo/evidence/task-57.17/`.

English:
- Searches: Jerusalem (06), the small yishuv "Mevo Betar" finds Mevo Beiter, Jerusalem, Israel (07), Springfield lists MO, MA, IL, OR, OH, VA (08), and a no-match string (09).
- Saving: a saved result is added unselected (10). Tapping a "Saved" result closes without a duplicate (11, 12).
- Drawer: lists the time-zone city plus the saved cities; selecting Springfield gives plausible zmanim, sunrise 7:20 AM / sunset 4:57 PM local (13–15).
- Location granted with a GPS fix in Lakewood, NJ: the Cities row shows "Lakewood / From your device's location"; TASK-44 naming works (17–19).
- Revoked (`pm revoke`): the drawer, Cities row and zmanim switch to Jerusalem, 6:32 AM / 4:37 PM (20–22). With "don't ask again" set, the row says "in system settings" and opens App info (16, 23, 25).
- Re-granted: Lakewood is back and selected, and the existing zone-mismatch notice shows (26).
- About shows a "City data" row: GeoNames, CC BY 4.0 (27).
- Walkthrough city page: "Add city" opens the same picker, and picking London returns to the walkthrough (28–30).

Hebrew (app locale iw, Gboard Hebrew layout):
- About shows "נתוני הערים" (31). The drawer shows ספרינגפילד, מבוא ביתר and לונדון (32). Cities shows "מיזורי, ארצות הברית", "מחוז ירושלים, ישראל" and "אנגליה, בריטניה" (33).
- Searches: ירושלים (34), מבוא ביתר with "שמורה" (35), ספרינגפילד with the state shown (36; taken before the West Springfield fix, so Massachusetts appears twice), and the no-match message for שדגכע (37).
- Walkthrough city page (38).

No crashes in logcat.

**Judea and Samaria and Jerusalem (owner decisions 2026-12-16, fixed before merge)**
Decision: Israeli communities in Judea and Samaria read "Judea and Samaria, Israel" / "יהודה ושומרון, ישראל" whether GeoNames files them under IL (IL.WE "Judea and Samaria Area") or PS ("West Bank"); never "West Bank" or "Palestine". All their populated places are bundled, like the rest of Israel. Wrong English names are fixed through an override table keyed by GeoNames id. Every Israeli region has a Hebrew name.
- Commits: 1f3970f (data, script, tables, tests), 93b8f90 (Ma'ale Adumim and Modi'in Illit found by their usual spelling), 923f087 (Jerusalem).
- Method (`scripts/geonames/judea_samaria.tsv`, documented in `scripts/geonames/README.md`): no GeoNames field separates Israeli communities from Palestinian towns cleanly. GeoNames' own code STLMT ("Israeli settlement") covers most communities, but it also covers Jerusalem neighbourhoods (including Mamilla in West Jerusalem), a park, a yeshiva and an industrial zone. It also misses Kiryat Arba (PPLL), Giv'at Ze'ev, Beit El, Itamar, Elon Moreh, Oranit and others, and Hebrew names don't separate them either (Palestinian towns have them too). So the list is explicit and reviewed:
  - all 193 PS STLMT places are listed: 179 as Israeli communities (WE), including GeoNames' duplicate and old entries, as for the rest of Israel; 14 as "-" (with reasons);
  - 12 PS places with other codes are added after checking Hebrew-named and Israeli-named PS places by hand; *Tekoa* 7870610 is the Palestinian village Tuqu' and is left out;
  - 29 IL places that GeoNames files under another district or none are added (Modi'in Illit, Tekoa, Kokhav HaShahar, Har Adar, Dolev…). They were found by checking IL places where most of the 15 nearest GeoNames features are in PS.
  - The script stops if a PS STLMT place is missing from the list, or if a listed id is not a populated place. Analysis scripts: `/Users/daniel/.paseo/evidence/task-57.17/judea-samaria/{mklist.py,find.py}`.
- Data: 229 places now read "Judea and Samaria, Israel" (180 newly bundled). `region_overrides.tsv` gives IL.WE "Judea and Samaria" / "יהודה ושומרון" and pins the Hebrew names of IL.01–IL.06 (IL.05 is now "מחוז תל אביב"). `english_overrides.tsv`: Beitar Illit (GeoNames "Battir", the Palestinian village next to it, which is GeoNames id 284376: under 5,000 people, not bundled; "Battir" no longer finds Beitar Illit), Ma'ale Adumim and Modi'in Illit (their usual spelling did not find GeoNames'), Tzofim (GeoNames "Zufin"), and 5 capitalization fixes. Added Hebrew names: Beit El (12156437), and for Jerusalem below.
- Also fixed: every Israeli place now has Asia/Jerusalem. GeoNames gave the PS-coded communities Asia/Hebron and two Golan places Asia/Damascus. Their daylight-saving dates differ from Israel's (Hebron on 2 days in 2027 with the host's tzdata, Damascus about 146 days), so zmanim would show an hour off on those days.
- Limits: new Israeli communities GeoNames codes other than STLMT need the manual steps repeated at the next refresh. IL.WE places are labelled as GeoNames files them (except the two Jerusalem neighbourhoods below), including Shilat (former no man's land). GeoNames' duplicate entries show as separate results (three Ma'ale Adumim rows, the most populous first). GeoNames' transliterations stay as display names (*Qiryat Arba‘*, *Kefar ‘Eẕyon*), as for the rest of Israel.
- Jerusalem (owner decision 2026-12-16, answering my question: "All in Jerusalem"): the bundled places inside Jerusalem's municipal boundary that GeoNames files under PS or IL.WE read "Jerusalem, Israel" / "מחוז ירושלים, ישראל" (IL.06) with Asia/Jerusalem. They are listed in `scripts/geonames/jerusalem.tsv`, keyed by GeoNames id: 7303419 East Jerusalem, 6945291 Old City, 281818 Shu'fat, 284335 Beit Hanina, 281717 Sur Bahir and 7890300 Wadi al-Joz (all PS.WE, 5,000+ people); 281289 Yafé Nof (West Jerusalem) and 284305 Beit Safafa (both IL.WE). Before, the PS six read "West Bank, Palestine" with Asia/Hebron. Palestinian towns outside the municipality (Abu Dis, al-Eizariya, Bethlehem…) keep GeoNames' labels. Hebrew names added for Shu'fat (שועפאט), Beit Hanina (בית חנינא), Sur Bahir (צור באהר) and Wadi al-Joz (ואדי ג׳וז), which GeoNames lacks. Limit: PS-coded Jerusalem neighbourhoods with no population (Silwan, Jabal al-Mukabbir…) are not bundled, as before; the PS STLMT Jerusalem neighbourhoods stay "-" in `judea_samaria.tsv` (IL has its own entries for them).
- Gate on 923f087: assembleDebug, testDebugUnitTest and verifyRoborazziDebug BUILD SUCCESSFUL (1026 tests, 0 failures, 8 skipped); lintDebug, run separately, BUILD SUCCESSFUL; generator tests (`python3 -I scripts/geonames/test_build_city_data.py`, 16 tests) OK; the build is byte-identical on a rerun. (93b8f90 passed the same gate.)
- Emulator (fresh emulator, Asia/Jerusalem; 93b8f90 debug build for 10–44, 923f087 for 50–60), evidence in `/Users/daniel/.paseo/evidence/task-57.17/judea-samaria/`:
  - English: Beitar Illit, Ariel, Ma'ale Adumim, Efrata (search "Efrat"), Qiryat Arba‘, Ofra and Kefar ‘Eẕyon all read "Judea and Samaria, Israel" (10–16, 42); "Battir" finds nothing (17); "Modiin Illit" finds Modi'in Illit (43).
  - Hebrew: ביתר עילית, אריאל, מעלה אדומים, אפרת, קריית ארבע, עפרה, כפר עציון and מודיעין עילית all read "יהודה ושומרון, ישראל" (30–36, 38).
  - Saving Beitar Illit stores it in English with IL / IL.WE / Asia/Jerusalem, and Cities shows it as "Judea and Samaria, Israel" and "יהודה ושומרון, ישראל" (40, 41).
  - Jerusalem: before the decision, East Jerusalem and the Old City read "West Bank, Palestine" (18, 37, 44). On 923f087, Jerusalem, East Jerusalem, the Old City, Shu'fat and Beit Hanina read "Jerusalem, Israel" (50–52, 54). In Hebrew, ירושלים, מזרח ירושלים, העיר העתיקה, שועפאט, בית חנינא and צור באהר read "מחוז ירושלים, ישראל" (55–59). Bethlehem stays "West Bank, Palestine" / "הגדה המערבית, פלסטין" (53, 60).
- Release APK of 923f087: `apk-release-923f087.apk` in the same folder.

TASK-44: the current-location name still comes from the geocoder (Lakewood). In Hebrew it stays "Lakewood" because the geocoder had no Hebrew name; this is TASK-44's fallback, and a draft proposes naming from GeoNames. TASK-41 (per-widget cities) is not implemented on master; the stored `geonameId` gives it a stable city key when it is built.

**Limitations**
- Judea and Samaria: see its section above. Outside Israel, 2,459 of 3,743 regions have no Hebrew name, so the Hebrew UI shows them in English (every Israeli region now has one).
- Usual English spellings miss some GeoNames transliterations (Kochav Yaakov vs *Kokhav Ya‘aqov*); the Hebrew name always finds them.
- A few same-named places read identically (two Springfields in Pennsylvania). West Springfield, MA's wrong GeoNames Hebrew name ("ספרינגפילד") is corrected in the override table.
- Odd GeoNames English names: Pujiang, City of Taguig, "H̱" romanization.
- Historic names (Bombay) are not searchable. Five Towns has no GeoNames place and keeps its stored English name.
- A Hebrew query only finds places that have a Hebrew name; other places are found by Latin-script queries, also in the Hebrew UI.

All of these are written up as proposed drafts in `backlog/handover/TASK-57.17.md`.

**Store listing:** no label. Store screenshot 8 (Cities drawer) looks the same: same layout, names now from GeoNames. No store-text claim mentions the city list or a city count. Nothing under fastlane/ was touched.

2026-12-16 coordinator: handover drafts filed as DRAFT-29 DRAFT-30 DRAFT-31 DRAFT-32 DRAFT-33 DRAFT-34 DRAFT-35 DRAFT-36 DRAFT-37 DRAFT-38 .

2026-12-16 coordinator: merged; local gate passed (--no-daemon); generator tests pass; CI on master passed (run 49794589934). TASK-57.33 and TASK-57.34 (folded in) are archived.
<!-- SECTION:NOTES:END -->
