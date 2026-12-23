---
id: TASK-135
title: >-
  Negative elevation (below sea level, low-ground GPS fix, legacy Tiberias)
  crashes the app and silently stops reminders and widgets
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T13:28:34Z'
updated_date: '2026-12-23T15:56:33Z'
field_updated_at:
  content: '2026-12-23T14:29:58.810Z'
  status: '2026-12-23T15:56:33.740Z'
  assignee: '2026-12-23T15:56:33.740Z'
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Coordinator (2026-12-23): re-checked on master a1628288; the Dead Sea repro still fails ("Elevation cannot be negative"). Since TASK-132 the GPS altitude is never used for any time (city heights come from the bundled data), but LocationService still stores fix.altitude and ZmanimRepository.createCalendar still passes location.elevation to GeoLocation. Owner: run after TASK-133.1, which rewrites createCalendar and adds per-row elevation; re-read the code after it merges and apply the fix there (never pass a negative height; store GPS altitude as 0 or ≥ 0).
<!-- SECTION:NOTES:END -->
