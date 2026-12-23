---
id: TASK-139
title: Remove the unused Location.elevation field
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T16:05:39Z'
updated_date: '2026-12-23T18:37:25Z'
field_updated_at:
  status: '2026-12-23T18:37:25.437Z'
  assignee: '2026-12-23T17:53:15.591Z'
  content: '2026-12-23T18:37:25.437Z'
labels:
  - cleanup
  - location
dependencies: []
workflow_history:
  - at: '2026-12-23T17:52:58Z'
    status: To Do
  - at: '2026-12-23T17:53:15Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T18:02:32Z'
    checked: {ac: [1, 2]}
  - at: '2026-12-23T18:37:25Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-135. Since TASK-132/133.1 no time reads `Location.elevation`: every calendar is built by `ZmanimMethodCalendar.calendar(date, location, height)` from the city data's height, and TASK-135 made a new GPS fix store 0. The field survives only in stored JSON (legacy fixes with their GPS altitude, pre-v0.4.7 cities with the list's height, e.g. Tiberias -200), dayinfo's `--location LAT,LON,ELEV,...` header, and tests. Proposal: drop the field (check the Json config ignores unknown keys first), change dayinfo's `--location` to ignore or reject the elevation part, and update the tests that set it (`ZmanimRepositoryTest` "a GPS fix's altitude is never used", `SavedCitiesUpgradeTest`). Low priority: nothing is wrong today.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Location.elevation is removed; stored settings with the old field (legacy GPS fixes, pre-v0.4.7 cities such as Tiberias -200) still load
- [x] #2 dayinfo --location accepts the old LAT,LON,ELEV,ZONE form (ignoring ELEV, documented) or rejects it with a clear error; the README matches
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Location.kt: drop the elevation field (and its use in Location.JERUSALEM); keep a KDoc note that stored JSON may still carry a legacy "elevation" key, ignored on read. Every Json that reads Location (PreferencesRepository, CityHeightMigration) already has ignoreUnknownKeys = true. The key is dropped from storage the next time the list or fix is re-encoded (saving a city, the height migration); nothing reads it.
2. Main users: LocationService (stop passing elevation = 0.0); KDoc references to [Location.elevation] in ZmanimMethodCalendar, ZmanimRepository, CandleLightingRule reworded to 'a GPS altitude, which is not stored'.
3. dayinfo: --location / --device-location / --set currentLocation= take LAT,LON,ZONE[,NAME[|COUNTRY[|HEIGHT]]]; the old LAT,LON,ELEV,ZONE form (used in task notes, e.g. TASK-127/135) is still accepted with ELEV ignored (a number in the third place is ELEV, a zone never parses as a number). Header/settings lines drop the 'm' elevation; cityLocation emits the new form. Usage text + README Day info updated. Test in DayInfoReportTest that both forms give the same report.
4. Tests: ZmanimRepositoryTest (newYork, 'a GPS fix's altitude is never used' -> decode a stored fix with elevation 2000 and compare; negative-height test keeps placeHeight -430 and a Tiberias/Dead Sea decoded from JSON with elevation -200/-430/NaN-free), SavedCitiesUpgradeTest (old JSON with elevation still loads, lat/lon/zone kept; 'never rewrites' assertion becomes: names stay English, no other change than the dropped key), LocationServiceTest, CityRepositoryTest, ScreenshotHarness, CandleLightingEngineTest, and KosherJava-oracle tests that passed location.elevation (pass 0.0).
5. Gate: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug with the daemon registry flag; record in notes.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implemented per plan.
- Location.elevation removed (and Location.JERUSALEM's 754). PreferencesRepository and CityHeightMigration read Location JSON with ignoreUnknownKeys = true, so stored JSON with "elevation" still loads; the key is dropped the next time the saved list or the fix is written. A downgrade reads JSON without it as the old default 0.0.
- LocationService no longer passes elevation. KDoc mentions of [Location.elevation] in ZmanimMethodCalendar (2 comment lines only), ZmanimRepository and CandleLightingRule reworded. PROJECT_SPEC/ARCHITECTURE_SPEC lines that said elevation is persisted updated.
- dayinfo: --location/--device-location/--set currentLocation= are LAT,LON,ZONE[,NAME[|COUNTRY[|HEIGHT]]]; the old LAT,LON,ELEV,ZONE form (used in TASK-127/135 notes) still works with ELEV ignored (a number in the third place is ELEV; a zone never parses as one). Header and settings lines no longer print an elevation. Usage text and README Day info updated.
- Tests: SavedCitiesUpgradeTest loads the legacy JSON (754/10/20 cities, Tiberias -200, a Dead Sea fix at -430) and computes; the 'never rewrites' check now allows only the dropped elevation key. ZmanimRepositoryTest: 'a GPS fix's altitude is never used' removed (a Location can't carry one; the stored-JSON case is SavedCitiesUpgradeTest's); the below-sea-level test keeps placeHeight -430 / Tiberias -200 = sea level, and the calendar(-430) test is unchanged. LocationServiceTest asserts the stored fix JSON has no altitude (190, -430). New DayInfoReportTest.locationTakesLatLonZoneAndStillReadsTheOldElevationForm (old form with -430/0/2000.5 gives the identical report; bare/comma-name/height forms; 2- and 3-part-numeric forms rejected with the usage). ~60 positional Location(lat, lon, ELEV, zone, ...) test constructions dropped the ELEV argument; KosherJava oracle tests pass 0.0.

Verification (on the commit below's tree): set -a && . ./.env && set +a && ./gradlew -Dorg.gradle.daemon.registry.base=$PWD/.gradle/daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug -> BUILD SUCCESSFUL; 1427 tests, 9 skipped, 0 failures, 0 errors; Roborazzi verify passed (no screenshot changes). scripts/dayinfo 2026-12-25 --location '31.2,35.4,-400,Asia/Jerusalem,Dead Sea' --brief and the same without -400: both exit 0 with identical output (/tmp/t139-old.txt, /tmp/t139-new.txt). No emulator needed (no UI or device behaviour changed).

Rebased on origin/master after TASK-133.2/133.3 (b4e1a895). One new call site: ZmanimMethodDetailsTest's newYork passed elevation = 10.0, removed. Gate re-run on the rebased tree (assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug, daemon registry flag): BUILD SUCCESSFUL; 1478 tests, 9 skipped, 0 failures, 0 errors; Roborazzi verify passed.

CI run 51407326658 passed on master (3ba536dd8e6fe3b722ebf9d4b0a32ec0e5edabcc).
<!-- SECTION:NOTES:END -->
