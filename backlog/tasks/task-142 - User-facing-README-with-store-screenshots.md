---
id: TASK-142
title: User-facing README with store screenshots
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T20:09:02Z'
updated_date: '2026-12-23T20:09:02Z'
field_updated_at:
  status: '2026-12-23T20:09:02.993Z'
  assignee: '2026-12-23T20:09:02.993Z'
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
- [ ] #1 README.md is user-facing: description, screenshots from the store images, features, install channels with links, short build instructions, licence
- [ ] #2 Wording follows the store/F-Droid text; nothing under fastlane/ is changed
- [ ] #3 The dayinfo and other developer documentation is kept in a developer doc and every reference to it (AGENTS.md, specs) points to the new place
- [ ] #4 Rendered on GitHub-flavoured Markdown: images load from their repo paths, links work (checked with a local Markdown render or gh)
<!-- AC:END -->
