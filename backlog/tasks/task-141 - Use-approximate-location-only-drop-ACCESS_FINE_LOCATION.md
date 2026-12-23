---
id: TASK-141
title: 'Use approximate location only: drop ACCESS_FINE_LOCATION'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T19:47:35Z'
updated_date: '2026-12-23T19:47:41Z'
field_updated_at:
  status: '2026-12-23T19:47:41.065Z'
  assignee: '2026-12-23T19:47:41.065Z'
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
- [ ] #1 The manifest declares only ACCESS_COARSE_LOCATION (check the merged manifest of the release build: no ACCESS_FINE_LOCATION from any library)
- [ ] #2 The app requests only coarse location; the location request and provider order suit a coarse grant (no provider that needs fine, a quality that fits coarse) and a fix is still obtained within the timeout
- [ ] #3 Strings, walkthrough and Settings texts, specs (PROJECT_SPEC, ARCHITECTURE_SPEC, privacy policy if in the repo) no longer say precise location; any store-text change is listed for the owner, not committed under fastlane/
- [ ] #4 Existing users who granted fine location keep working (coarse is implied); tests cover the permission set and the fixer with coarse-only providers
<!-- AC:END -->
