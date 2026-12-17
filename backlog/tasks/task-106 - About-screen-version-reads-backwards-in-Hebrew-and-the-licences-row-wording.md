---
id: TASK-106
title: 'About screen: version reads backwards in Hebrew, and the licences row wording'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T19:27:14Z'
updated_date: '2026-12-17T12:05:37Z'
labels:
  - ui
  - hebrew
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Two small text fixes on the About screen (merged from DRAFT-36 and DRAFT-37, owner 2026-12-16).

1. In Hebrew, About shows the version as "dev-debug-0.0.0" instead of "0.0.0-dev-debug" (`31-about-he.png`): the version string is laid out right-to-left. This predates TASK-57.17.

Proposal: wrap the version text in an LTR direction (BidiFormatter or `⁦…⁩`), as other Latin values are shown in RTL.

2. The About row "Open-source licenses" says "View the third-party library licenses", but the notices now also cover GeoNames city data (TASK-57.17 added a "City data" row too). Minor copy mismatch.

Proposal: "View the third-party licenses" (Hebrew: "הצגת הרישיונות של צד שלישי").
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 In Hebrew, the About version row reads left-to-right (e.g. 0.0.0-dev-debug), using the app's existing LTR approach
- [ ] #2 The Open-source licenses row subtitle reads 'Levana is MIT-licensed. View the third-party licenses' / 'לבנה מופצת ברישיון MIT. הצגת הרישיונות של צד שלישי'
- [ ] #3 Only the affected About screenshot baselines are re-recorded; gate (assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug) passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. AboutScreen: set textDirection = TextDirection.Ltr on the version Text (same approach as DayDetailScreen times).
2. Update about_licenses_summary in values and values-iw (keep the MIT sentence, drop 'library').
3. Re-record settings_about_en_light / settings_about_he_dark, compare before/after; no store screenshot shows About (checked STORE_LISTING/phoneScreenshots).
4. Run gate, quick Hebrew emulator check, record evidence.
<!-- SECTION:PLAN:END -->
