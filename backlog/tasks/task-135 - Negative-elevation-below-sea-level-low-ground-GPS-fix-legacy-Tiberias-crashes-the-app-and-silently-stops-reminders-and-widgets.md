---
id: TASK-135
title: >-
  Negative elevation (below sea level, low-ground GPS fix, legacy Tiberias)
  crashes the app and silently stops reminders and widgets
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T13:28:34Z'
updated_date: '2026-12-23T16:20:29Z'
field_updated_at:
  status: '2026-12-23T16:20:29.479Z'
  assignee: '2026-12-23T15:56:33.740Z'
  content: '2026-12-23T16:20:29.479Z'
labels:
  - bug
  - zmanim
  - location
  - crash
dependencies:
  - TASK-133.1
workflow_history:
  - at: '2026-12-23T14:26:55Z'
    status: To Do
  - at: '2026-12-23T15:56:33Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T16:20:29Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found by the TASK-121 halachic review (Fable reviewer, reproduced on an emulator) and confirmed by a follow-up investigation.

## What happens
KosherJava `GeoLocation.setElevation` throws `IllegalArgumentException("Elevation cannot be negative")` by design (2.5.0 `GeoLocation.java:100-107`; the constructor calls it). This is deliberate and unchanged in 3.x. Its Javadoc (master `GeoLocation.java:123-127`) says below-sea-level places "should use a sea level value", and issue KosherJava/zmanim#132 (Dead Sea, −400 m) was closed by the author with the same answer. Hebcal's port also rejects negative elevation. So KosherJava supports the Dead Sea with elevation 0.

Levana stores the raw GPS altitude (`LocationService.kt:38,89`, `Location.getAltitude()`, which is WGS84 **ellipsoid** height, not sea level; `hasAltitude()` and the MSL altitude are not used, although minSdk 34 has `getMslAltitudeMeters()`). It passes this to `GeoLocation` in `ZmanimRepository.createCalendar` (`:287-296`). The app never calls `setUseElevation(true)` and uses only sea-level sunrise and sunset, so elevation changes no time. It can only crash.

## Impact
- Calendar, Zmanim and day sheet crash (no catch). The bad fix stays stored (`PreferencesRepository.kt:284-292`: a new fix within 500 m with the same name is not written), so the app crashes on every launch until data is cleared (emulator crash loop, TASK-121 Fable report `emulator-negative-altitude.md`).
- Reminders: alarm rebuild fails and is logged and swallowed (`NotificationAlarmRebuilder.kt:259-268`), so reminders silently stop. `DailyNotificationWorker.doWork` fails, so holiday and fast notices are skipped. Widgets fail to render (`WidgetUpdater.kt:71`).
- Who: below sea level (Tiberias and the Kinneret, Beit She'an, Jordan Valley, Dead Sea). Probably also low ground where the geoid is below the ellipsoid (New York about −33 m: Brooklyn, Lakewood, Five Towns; similar in Miami). Not confirmed on a physical phone.
- Likely also: the retired `cities.json` (up to v0.4.6, removed in 02844adb / TASK-57.17) had `Tiberias "elev": -200`, and `LegacyCities.kt:5-7` keeps a legacy saved city's elevation. A Tiberias city saved before v0.4.7 may still hold −200. Verify on an upgraded install.

## Repro
`scripts/dayinfo 2026-12-25 --location "31.2,35.4,-400,Asia/Jerusalem,Dead Sea"` prints "dayinfo: Elevation cannot be negative". The tool exits 0 on this error, a small quirk of its own.

## Proposal
1. Pass elevation 0.0 in `createCalendar`. This fixes stored fixes and legacy cities with no migration.
2. In `LocationService`, store `mslAltitudeMeters.coerceAtLeast(0.0)` when `hasMslAltitude()`, else 0, or simply 0.
3. Tests:
   - −430 m gives the same times as 0 m.
   - NaN does not throw.
   - A negative-altitude fix is stored with elevation ≥ 0.
   - A legacy Tiberias at −200 does not throw.
4. Follow-up: check Play vitals for this exception. Optionally log the altitude fields on a physical phone in Brooklyn, Lakewood or Miami.

Originating task: TASK-121.
<!-- SECTION:DESCRIPTION:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Re-checked after TASK-133.1 (base ad7e4359): the Dead Sea repro already works (exit 0, full report), because every calendar now goes through ZmanimMethodCalendar.calendar(date, location, height) with the city data's Int height, and its callers only use a height when > 0 (Method 5's high calendar, candle lighting from elevation). Location.elevation (GPS altitude) is no longer read by any time.
2. Harden the one place a GeoLocation is built (ZmanimMethodCalendar.calendar): coerce the height to >= 0, so a negative GeoNames height (Tiberias, Dead Sea) or a future caller can never throw. Heights are Int there, so NaN cannot reach it.
3. LocationService: stop storing the GPS altitude; a fix is stored with elevation 0 (nothing reads it). Drop Fix.altitude.
4. dayinfo: an argument error (or a calculation's IllegalArgumentException) still prints the error and usage, but the script exits 2; --help still exits 0.
5. Tests: ZmanimRepositoryTest — a location at -430 m (elevation) and with placeHeight -430 gives the same times as 0 m in every method, including candle lighting from elevation; NaN elevation doesn't throw; calendar() with a negative height equals sea level; a legacy Tiberias saved at -200 m (stored prefs JSON) loads and computes. LocationServiceTest — a fix at -430 m altitude is stored with elevation 0.
6. Gate + verifyRoborazziDebug + dayinfo repro; evidence in notes.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Task agent (2026-12-23), base ad7e4359.

Finding: after TASK-133.1 the Dead Sea repro already worked on this base (exit 0, full report): every calendar is built by ZmanimMethodCalendar.calendar(date, location, height) with the city data's Int height, and its two height callers (Method 5's high calendar, candle lighting from elevation) only use a height > 0. Location.elevation (the GPS altitude) was no longer read by any time, but a fix still stored it.

Changes:
- ZmanimMethodCalendar.calendar: height.coerceAtLeast(0) — the single place the app builds a GeoLocation (sea-level and height calendars, candle lighting, dayinfo all go through it), so no negative height can reach KosherJava. Heights there are Int, so NaN can't reach it either.
- LocationService: a fix is stored with elevation 0 (GPS altitude is ellipsoid height, can be below 0, and nothing reads it); Fix.altitude dropped. Location.elevation documented as legacy.
- dayinfo: an argument/calculation error (IllegalArgumentException) still prints the error and usage, and now the script exits 2 (DayInfoTool writes app/build/dayinfo/failed); --help exits 0. README notes it. --batch unchanged (a failing line is reported, exit 0) — see handover draft.

Tests (new):
- ZmanimRepositoryTest 'a height below sea level gives the sea-level times and never throws': Dead Sea at elevation -430, NaN, placeHeight -430 and both give the same zmanim, Shabbat card (local custom and own 20 min from elevation), candle-lighting instant and fast as 0 m, in every method; a legacy Tiberias at -200 equals it at 0.
- ZmanimRepositoryTest 'a calendar below sea level is the sea-level calendar': calendar(…, -430) has elevation 0 and the sea-level sunrise/sunset even with useElevation on.
- LocationServiceTest 'a fix below sea level is stored at 0 m' (altitude -430 → elevation 0, and it computes); the existing stored-fix test now expects 0.
- SavedCitiesUpgradeTest 'aCitySavedBelowSeaLevelAndAFixBelowItLoadAndCompute': prefs JSON with Tiberias saved at -200 and a stored fix at -430 load, and every method computes the same zmanim as at 0 with candle lighting.

Verification (working tree on ad7e4359 + this change):
- Gate with :app:verifyRoborazziDebug: BUILD SUCCESSFUL; 1427 unit tests, 0 failures, 9 skipped; lint and Roborazzi verify pass (log /tmp/t135/gate.log).
- scripts/dayinfo 2026-12-25 --location "31.2,35.4,-400,Asia/Jerusalem,Dead Sea": exit 0, full report (/tmp/t135/deadsea.txt). scripts/dayinfo 2026-12-25 --clock 13: exit 2 with the error and usage. scripts/dayinfo --help: exit 0.
- Not checked: a physical phone's altitude fields (task proposal 4) and Play vitals — owner/coordinator follow-ups. No emulator needed: the crash path is pure JVM code.

Handover: backlog/handover/TASK-135.md (2 drafts: remove Location.elevation; dayinfo --batch exit code).

CI run 51377406060 passed on master (d07a9551) on a re-run of the failed job; the first attempt failed only CityPickerViewModelTest.aCitySavedWithAMergedIdShowsAsSaved, unrelated (timing race, filed as a draft). Drafts from the handover: DRAFT-78, DRAFT-79.
<!-- SECTION:NOTES:END -->
