---
id: TASK-106
title: 'About screen: version reads backwards in Hebrew, and the licences row wording'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T19:27:14Z'
updated_date: '2026-12-17T12:32:05Z'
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
- [x] #1 In Hebrew, the About version row reads left-to-right (e.g. 0.0.0-dev-debug), using the app's existing LTR approach
- [x] #2 The Open-source licenses row subtitle reads 'Levana is MIT-licensed. View the third-party licenses' / 'לבנה מופצת ברישיון MIT. הצגת הרישיונות של צד שלישי'
- [x] #3 Only the affected About screenshot baselines are re-recorded; gate (assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug) passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. AboutScreen: set textDirection = TextDirection.Ltr on the version Text (same approach as DayDetailScreen times).
2. Update about_licenses_summary in values and values-iw (keep the MIT sentence, drop 'library').
3. Re-record settings_about_en_light / settings_about_he_dark, compare before/after; no store screenshot shows About (checked STORE_LISTING/phoneScreenshots).
4. Run gate, quick Hebrew emulator check, record evidence.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit 4d961c7f (gate ran on the identical working tree before commit).

Changes: AboutScreen wraps the version with the existing BidiFormatter approach (as ContactBirthdayScreen), unicodeWrap with TextDirectionHeuristicsCompat.LTR in the layout's direction; a no-op in English. Chose this over TextDirection.Ltr (DayDetailScreen) because an LTR paragraph would align the line to the left in RTL. about_licenses_summary: 'library' / 'ספריות' dropped, MIT sentence kept. SettingsScreenshotTest.about now matches the version as a substring, since in Hebrew it carries bidi marks.

Results:
- Gate: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug — BUILD SUCCESSFUL (log /Users/daniel/.paseo/evidence/task-106/gate.log).
- Baselines re-recorded: only settings_about_en_light, settings_about_he_dark. Before/after: /Users/daniel/.paseo/evidence/task-106/{before,after}/. Hebrew now reads 1.2.3-test (was test-1.2.3), right-aligned; the licences subtitle fits on one line in Hebrew.
- Emulator (Levana_Agent_Template_API_36_1, app locale iw, debug build): About shows 0.4.7-debug left-to-right, right-aligned, and the new Hebrew subtitle. Evidence: /Users/daniel/.paseo/evidence/task-106/emulator_about_he.png and .xml.
- Store listing: no store screenshot shows About (phoneScreenshots 1-8, STORE_LISTING.md), and the store text doesn't use this wording; no store-listing label.

CI run 50052285719 passed on master (303c7797158b1b2646115042f391e3c59d9d7306).
<!-- SECTION:NOTES:END -->
