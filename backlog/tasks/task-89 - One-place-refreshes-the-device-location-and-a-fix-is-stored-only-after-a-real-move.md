---
id: TASK-89
title: >-
  One place refreshes the device location, and a fix is stored only after a real
  move
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T20:05:25Z'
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
- [x] #1 The shell, Locations settings and the walkthrough use one shared location refresh; the duplicated fetch/permission/store code is gone
- [x] #2 A new fix within about 500 m with the same names writes nothing (no preferences emission), so no Fasts refresh, alarm reconcile or widget redraw follows; a real move still updates
- [x] #3 Gate passes; emulator check: reopening the app at the same mock location causes no re-post or widget redraw (logcat), moving the mock location updates the city
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. LocationService takes PreferencesRepository and gains suspend refresh(): fetch (permission checked inside) + store. Koin wiring updated; no new type.
2. Shell ON_RESUME (throttle unchanged in ShellViewModel), Locations settings grant and walkthrough grant call locationService.refresh(); their fetch+store copies and now-unused PreferencesRepository injections go.
3. PreferencesRepository.updateCurrentLocation keeps the stored fix when the new one is within 500 m and has the same names (edit writes nothing, so DataStore emits nothing); otherwise stores it. Small private distance helper (haversine).
4. Tests: same place/same names -> no emission; >500 m move -> stored; same place but new names -> stored; refresh() stores via the repository; walkthrough test wiring updated.
5. Gate + emulator check (mock location same/moved; logcat for reposts/widget redraws).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope: (1) one shared function/singleton does fetch + permission check + store; the shell, Locations settings and the walkthrough call it instead of their own copies (keep the shell's 60 s throttle behaviour). (2) Store a new fix only if it moved more than about 500 m or its names changed, so location jitter stops triggering fast-notice refreshes, alarm reconciles and widget redraws (DRAFT-42, archived). Out of scope: a new DevicePosition type, fix timestamps, a staleness rule, re-grant handling (DRAFT-35 stays a draft).

Implementation (task agent, 2026-12-16):
- LocationService.refresh() is the one fetch + permission check + store (getCurrentLocationOrNull folded into it). The shell's ON_RESUME (ShellViewModel 60 s throttle unchanged), Locations settings on a new grant and the walkthrough's location grant each call it; their own fetch/store copies and the shell's PreferencesRepository injection are gone.
- PreferencesRepository.updateCurrentLocation writes nothing when the stored fix is < 500 m away (Location.distanceBetween) with the same name and localizedNames; DataStore then emits nothing. A shared decodeFix() replaces the read path's inline decode.
- Main code vs master: 6 files, +35/-39. No new types or layers.

Tests (data/LocationServiceTest, now over refresh()): no permission stores nothing; recent last-known fix stored, named, device-zoned; fresh fix from fused; a failed fix (providers off) keeps the stored one; ~330 m same names -> no preferences emission and the stored fix stays; ~670 m move -> stored and emitted; same place with new names -> stored. Mutation check: with the threshold set to 0 the no-emission test fails.

Verification, tested commit 89463b96 (gate) / d5bbaea3 (emulator; 89463b96 only changes a KDoc and drops a default argument):
- Gate: ./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug -> BUILD SUCCESSFUL (/Users/daniel/.paseo/evidence/task-89/gate.log).
- Emulator (own headless Levana_Agent_Template_API_36_1, mock 'fused' test provider, zone Asia/Jerusalem): first fix at 39.15,-123.21 stored as Ukiah, widget REFRESH broadcasts at 21:32:03. Two reopens >60 s apart at ~100 m and ~120 m jitter: the stored fix unchanged and no widget REFRESH broadcast after 21:32:03 (broadcasts-after-05.txt); appops shows the app read location on those opens. (The first jitter reopen also changed the store's mtime: the zone-mismatch notice key was written once, Ukiah vs Jerusalem zone, not the fix.) Move ~1.1 km -> stored 39.16, widget REFRESH at 21:38:07; move to 37.7749,-122.4194 -> stored and drawer's Selected city shows San Francisco (08-drawer-sf.png). No Levana worker/notification lines in logcat on the jitter reopens.
- Evidence: /Users/daniel/.paseo/evidence/task-89/emulator/ (screens, logcat-*.txt, broadcasts-*.txt, reopen.sh).
- Limitations: no widget was placed on the launcher; redraws are evidenced by WidgetUpdater's REFRESH broadcasts, not a visible widget. No fast falls tomorrow, so a fast re-post could not be observed directly; it follows the same preferences emission, which the unit test shows does not happen. No handover findings.

CI run 49891281588 passed on master (c0c37b51d85f5035c10b8795f81e2797833c3a4e).
<!-- SECTION:NOTES:END -->
