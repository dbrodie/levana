---
id: TASK-76
title: Import/export counts use "event(s)" instead of plurals
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T09:53:14Z'
updated_date: '2026-12-16T10:38:28Z'
labels:
  - i18n
  - events
dependencies: []
priority: low
type: bug
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-32 (lint run on 739017a). Lint still reports three PluralsCandidate warnings in `app/src/main/res/values/localized_ui_strings.xml`:

- `events_exported` — "Exported %1$d event(s)" (line 22)
- `events_imported` — "Imported %1$d event(s)" (line 28)
- `events_import_skipped` — ", skipped %1$d duplicate(s)" (line 29)

Repro: `./gradlew :app:lintDebug`, then grep `PluralsCandidate` in `app/build/reports/lint-results-debug.txt`.

Proposal: turn them into plurals resources (English one/other; Hebrew one/two/many/other, as TASK-10 and TASK-32 did) and use `getQuantityString` where they are shown. Check the Hebrew strings too.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The exported, imported and skipped-duplicates counts use plurals resources (English one/other, Hebrew one/two/many/other) and read correctly for 1, 2 and more; lint reports no PluralsCandidate
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Replace events_exported, events_imported and events_import_skipped with plurals (English one/other; Hebrew one/two/many/other with verb agreement: יוצא/יובא אירוע אחד, דולגה כפילות אחת; יוצאו/יובאו שני אירועים, דולגו שתי כפילויות).
2. Add EventsResultText.kt helpers (exportedText, importedText) taking a Context, like SettingsStepperLabels; EventsScreen snackbar and import dialog use them. Composition stays "Imported N events" + optional ", skipped M duplicates".
3. Robolectric tests for 0, 1, 2, 5 in English and Hebrew (0 is reachable: exporting an empty list, importing only duplicates).
4. Build, unit tests, lint (no PluralsCandidate), verifyRoborazziDebug; emulator check in English and Hebrew.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit 4215d2a (code); notes committed on top.

Results: `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` exit 0. New EventsResultTextTest (6 tests: 0, 1, 2, 5 and Hebrew 20, English and Hebrew, with and without skipped) passes. Lint: 0 PluralsCandidate (0 errors, 86 warnings). The new Hebrew plurals add three UnusedQuantity "many" warnings, the same as the existing one/two/many/other plurals from TASK-10/TASK-32. No screenshot baseline shows these strings; none re-recorded, verifyRoborazziDebug passes.

Wording: English "Exported 1 event / N events", "Imported 1 event / N events", ", skipped 1 duplicate / N duplicates". Hebrew "יוצא אירוע אחד / יוצאו שני אירועים / יוצאו N אירועים", "יובא אירוע אחד / יובאו שני אירועים / יובאו N אירועים", ", דולגה כפילות אחת / , דולגו שתי כפילויות / , דולגו N כפילויות" (verb now agrees in number and gender). Composition unchanged: imported part + optional skipped part, via EventsResultText.kt helpers. Zero uses "other" (e.g. "Imported 0 events, skipped 5 duplicates", "יובאו 0 אירועים, דולגו 5 כפילויות").

Emulator (Levana_Agent_Template_API_36_1, headless, per-app locale iw for Hebrew): English import 1 -> "Imported 1 event"; 2 new + 1 dup -> "Imported 2 events, skipped 1 duplicate"; 2 new + 3 dup -> "Imported 2 events, skipped 3 duplicates"; export -> "Exported 5 events". Hebrew: "יובא אירוע אחד", "יובאו שני אירועים, דולגה כפילות אחת", "יובאו שני אירועים, דולגו 3 כפילויות", "יובאו 0 אירועים, דולגו 5 כפילויות", export "יוצאו 5 אירועים".

Evidence: /Users/daniel/.paseo/evidence/task-76/ (en-*.png/xml, he-*.png/xml, test CSVs, gradle.log).

2026-12-16 coordinator: merged; local gate passed; CI on master passed (run 49776042285).
<!-- SECTION:NOTES:END -->
