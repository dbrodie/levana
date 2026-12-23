---
id: TASK-141
title: 'Use approximate location only: drop ACCESS_FINE_LOCATION'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T19:47:35Z'
updated_date: '2026-12-23T20:31:26Z'
field_updated_at:
  status: '2026-12-23T20:31:26.068Z'
  assignee: '2026-12-23T19:47:41.065Z'
  content: '2026-12-23T20:31:26.068Z'
labels:
  - location
  - permissions
  - play
  - store-listing
dependencies: []
priority: medium
ordinal: 156000
workflow_history:
  - at: '2026-12-23T19:47:35Z'
    status: To Do
  - at: '2026-12-23T19:47:41Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T20:19:00Z'
    checked: {ac: [1]}
  - at: '2026-12-23T20:19:00Z'
    checked: {ac: [2]}
  - at: '2026-12-23T20:19:00Z'
    checked: {ac: [3]}
  - at: '2026-12-23T20:19:01Z'
    checked: {ac: [4]}
  - at: '2026-12-23T20:31:26Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decision (2026-12-23): Levana asks only for approximate (coarse) location. Play Console's App content flags ACCESS_FINE_LOCATION (Location permissions declaration, compliance deadline 2027-01-28); dropping it removes the need for that declaration.

Why coarse is enough: the app takes one fix while in use (no background location) for the zmanim (2-3 km of error moves them by seconds), the nearest place's name, and the candle-lighting custom by municipal boundary (TASK-125/132). Near a boundary (e.g. Jerusalem 40 min vs Mevaseret/Ma'ale Adumim 20-30) an approximate fix can pick the neighbouring custom; the owner accepts that: such a user can pick their city manually.

Today: the manifest declares ACCESS_FINE_LOCATION and ACCESS_COARSE_LOCATION; LocationService.PERMISSIONS requests both; PlatformLocationSource asks each provider (fused, network, GPS) for QUALITY_HIGH_ACCURACY; GPS_PROVIDER needs fine and will throw SecurityException without it (LocationFixer.attempt skips it).

Store listing / Play: the Data safety form may say precise location; the owner updates it at release. Any store text or walkthrough/permission rationale that says precise location must change (fastlane only with owner approval).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The manifest declares only ACCESS_COARSE_LOCATION (check the merged manifest of the release build: no ACCESS_FINE_LOCATION from any library)
- [x] #2 The app requests only coarse location; the location request and provider order suit a coarse grant (no provider that needs fine, a quality that fits coarse) and a fix is still obtained within the timeout
- [x] #3 Strings, walkthrough and Settings texts, specs (PROJECT_SPEC, ARCHITECTURE_SPEC, privacy policy if in the repo) no longer say precise location; any store-text change is listed for the owner, not committed under fastlane/
- [x] #4 Existing users who granted fine location keep working (coarse is implied); tests cover the permission set and the fixer with coarse-only providers
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Manifest: drop ACCESS_FINE_LOCATION; check merged release manifest (processReleaseManifest) has no FINE from libraries.
2. LocationService.PERMISSIONS = coarse only; hasLocationPermission checks coarse (also implied by a fine grant: Android grants coarse with fine, and upgrading keeps the grant).
3. PlatformLocationSource/LocationFixer: check on an own emulator (API 34+) which providers give a coarse-only app a fix and how fast with HIGH_ACCURACY vs BALANCED; keep GPS only if it works for coarse (Android 12+ fudges coarse fixes from any provider), else drop it; pick the quality from the measurements.
4. Tests: permission set is coarse only; fixer with coarse-only providers; a fine-only legacy grant still counts.
5. Texts/specs: privacy policy ("Use GPS" -> approximate), F-Droid COMPLIANCE, PROJECT_SPEC/ARCHITECTURE_SPEC wording, the candle-lighting height note that says GPS; list store-text changes for the owner (no fastlane edits).
6. Gate: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug; notes with evidence; handover file for discoveries.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implemented (branch task-141-coarse-location).

Changes
- Manifest: ACCESS_FINE_LOCATION removed. Merged release manifest (processReleaseMainManifest) declares only ACCESS_COARSE_LOCATION; no library adds FINE.
- LocationService.PERMISSIONS = [ACCESS_COARSE_LOCATION]; hasLocationPermission checks it.
- Emulator finding (API 36): Android rewrites every request of an approximate-only app to @10m LOW_POWER (dumpsys location), coarsens the fix (hAcc 2000 m), and holds a fresh request back until the app's last coarse fix is 10 min old (AOSP LocationProviderManager.calculateRequestDelayMillis). With the old 2-min last-known window, a cache 2-10 min old made every fresh request wait past our 15 s timeout (seen: fused+GPS registered, no provider request, nothing delivered). GPS_PROVIDER does answer a coarse-only app (fudged fix in 3.9 s), so it stays.
- LocationFixer: last-known accepted up to 10 min (Android's coarse interval); a fresh fix asks fused, network and GPS at once and takes the first (merge().firstOrNull(), the rest cancelled). Before, providers went one at a time, so a silent low-power fused provider (no Wi-Fi/cell location) used up the whole timeout and GPS was never asked.
- Request: no quality set (the system forces LOW_POWER for coarse anyway; QUALITY_HIGH_ACCURACY no longer means anything).
- Texts: no app string said precise location (unchanged). docs/privacy-policy.md: 'Use GPS' -> 'Use my location', approximate only, within about 2 km. docs/fdroid/COMPLIANCE.md permission list. PROJECT_SPEC (Locations) and ARCHITECTURE_SPEC (location fix) describe approximate-only.

For the owner (Play / store, not committed)
- Play Console: the Location permissions declaration no longer applies (no ACCESS_FINE_LOCATION). Data safety: change 'Precise location' to 'Approximate location'.
- Store text (fastlane) says only 'for your location or any city', still true: no change needed.
- Privacy policy content changed; its 'Effective date: October 18, 2026' was left as is (owner's call whether to bump it).
Store listing: the walkthrough's system permission dialog now offers approximate location only (no precise/approximate choice); no store screenshot shows that dialog.

Verification (tested code = this commit; the emulator APK was built from the same main sources)
- Gate: ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug -> BUILD SUCCESSFUL; 1499 tests, 0 failed, 9 skipped.
- New/changed tests: LocationServiceTest (PERMISSIONS and the declared manifest are coarse only; a coarse grant alone counts; a GPS fix is taken while fused stays silent), LocationFixerTest (first provider to answer wins; a silent provider does not use up the timeout; a 6-min-old last-known is used; 11-min-old ignored), WalkthroughSelectionTest (location permission is coarse only).
- Emulator (own headless Levana_Agent_Template_API_36_1, API 36, network provider off, fused+GPS on); evidence in /tmp/levana-emu-jt27_6_2/artifacts/:
  - 02-permission-dialog.png: walkthrough 'Use my location' -> system dialog 'access this device's approximate location?' with no precise toggle.
  - Coarse-only fresh fix: GPS delivered a coarsened fix (31.7658,35.2035, hAcc 2000) 3.9 s after the request (fused stayed silent at LOW_POWER for 15 s on the previous, sequential build).
  - Upgrade: master APK with FINE+COARSE granted (fused HIGH_ACCURACY fix in 4.4 s), then install -r of this build: COARSE stays granted, FINE no longer requested; the app stores the approximate last-known fix (7 min old) at once, no request.
  - GMS injects a cached fused fix every 10 min on this image, so after the upgrade the coarse cache never aged past 10 min and the fresh-request path was not re-run on the final build; it is covered by the 21:52 run (GPS) and unit tests.
- Limitations: emulator has no network (Wi-Fi/cell) location, so a fused low-power fix from network was not observed; real devices with Google location accuracy give it. Not tried on a de-Googled device.

CI run 51429935912 passed on master (a22dcff24288d80670ed0aac203340ef37ba0a32).
<!-- SECTION:NOTES:END -->
