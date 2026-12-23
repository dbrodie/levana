---
id: TASK-142
title: User-facing README with store screenshots
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T20:09:02Z'
updated_date: '2026-12-23T20:28:46Z'
field_updated_at:
  status: '2026-12-23T20:28:46.200Z'
  assignee: '2026-12-23T20:09:02.993Z'
  content: '2026-12-23T20:28:46.200Z'
labels:
  - docs
  - store-listing
dependencies: []
priority: medium
ordinal: 157000
workflow_history:
  - at: '2026-12-23T20:09:02Z'
    status: To Do
  - at: '2026-12-23T20:09:02Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T20:18:05Z'
    checked: {ac: [1, 2, 3, 4]}
  - at: '2026-12-23T20:28:46Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-23): replace README.md with a user-facing, inviting page. Today it is mostly developer material (a long dayinfo section). Base the wording on the store and F-Droid text (fastlane/metadata/android/en-US/full_description.txt, short_description.txt, title.txt) so little new copy is needed.

Contents:
- The name, a one-line description, the feature graphic or icon, and the store screenshots (fastlane/metadata/android/en-US/images/phoneScreenshots, referenced in place; do not copy, move or edit anything under fastlane/).
- What Levana does (features, from the store text), offline and privacy points, Israel and Diaspora, Hebrew and English.
- How to get it: Google Play, F-Droid if listed, GitHub releases (APK), with links; check which channels exist from specs/STORE_LISTING.md and docs/fdroid.
- Basic building instructions (JDK and Android SDK, ./gradlew assembleDebug), short.
- Licence, credits pointer (THIRD_PARTY_NOTICES, GeoNames/OSM as in About).
- Developer material moves out of the README: the dayinfo documentation goes to a developer doc (e.g. docs/DEVELOPMENT.md or scripts/README.md) and every pointer to README "Day info" (AGENTS.md, specs/DESIGN.md, others found by grep) is updated.

Note: the current store screenshots predate the zmanim methods and the 8-page walkthrough; the owner will refresh them at release, and the README picks them up automatically since it references them in place.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 README.md is user-facing: description, screenshots from the store images, features, install channels with links, short build instructions, licence
- [x] #2 Wording follows the store/F-Droid text; nothing under fastlane/ is changed
- [x] #3 The dayinfo and other developer documentation is kept in a developer doc and every reference to it (AGENTS.md, specs) points to the new place
- [x] #4 Rendered on GitHub-flavoured Markdown: images load from their repo paths, links work (checked with a local Markdown render or gh)
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Channels: only GitHub Releases is public (Play is closed testing; the F-Droid MR, TASK-53.6, is not submitted), so the README links only GitHub Releases.
2. Move the "Day info (debug helper)" section verbatim to docs/DEVELOPMENT.md (with the build command, the full Gradle check from AGENTS.md pointer, and the third-party notices regeneration note).
3. Rewrite README.md: title, feature graphic, short description, the store intro and feature list (Features section kept, per STORE_LISTING), screenshots in place in a table, privacy/offline, install (GitHub Releases), short build, developer pointer, licence and credits (THIRD_PARTY_NOTICES, GeoNames, OpenStreetMap).
4. Update pointers to README "Day info": AGENTS.md, specs/DESIGN.md, .agents/skills/android-debug/SKILL.md.
5. Verify: gh api markdown render, check image paths and relative links exist; Gradle assembleDebug testDebugUnitTest lintDebug; notes; commit named files.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Install channels: only GitHub Releases is public. Play is closed testing only (track "Closed testing - Alpha") and the F-Droid merge request (TASK-53.6) is not submitted, so the README links only github.com/dbrodie/levana/releases/latest. When either goes public, add its link to "Get Levana".

Changes:
- README.md rewritten for users: feature graphic, title/short/full description wording from fastlane en-US, the 8 store screenshots referenced in place (two rows of four, width 200), Features (the store bullets), Privacy (store line + the offline/network caveat from STORE_LISTING), Get Levana, short Building (JDK 17, Android SDK, ./gradlew :app:assembleDebug), the AI-generated note, Licence and credits (MIT, KosherJava, GeoNames, OpenStreetMap, THIRD_PARTY_NOTICES, About screen).
- docs/DEVELOPMENT.md (new): full build/test command pointer, third-party notices regeneration, and the "Day info (debug helper)" section moved verbatim.
- Pointers updated: AGENTS.md, specs/DESIGN.md, .agents/skills/android-debug/SKILL.md (README "Day info" -> docs/DEVELOPMENT.md "Day info"); specs/STORE_LISTING.md line on README updated. Nothing under fastlane/ changed. Note: docs/ is also the GitHub Pages source, so DEVELOPMENT.md will be published there too (like docs/fdroid/README.md).

Verification (tested on the working tree over 131b7d44):
- gh api markdown (gfm, context dbrodie/levana) for README.md and docs/DEVELOPMENT.md: 9 <img> kept with their repo-relative src; every relative link/image target exists; external links (releases/latest -> v0.4.8, KosherJava, GeoNames, OSM copyright) and raw master URLs of the images return 200. Visual render with headless Chrome: /tmp/task142/readme.png (graphic, 2x4 screenshots, sections all render).
- Gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug (daemon registry flag): BUILD SUCCESSFUL, 1494 tests, 0 failures, 9 skipped. Log: /tmp/task142/gradle-verify.log.

CI run 51429444253 passed on master (bf9d07fdb4646b170cf0f593a4dcc97a5cae571b).
<!-- SECTION:NOTES:END -->
