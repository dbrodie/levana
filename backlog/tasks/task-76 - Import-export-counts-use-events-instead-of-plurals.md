---
id: TASK-76
title: Import/export counts use "event(s)" instead of plurals
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T09:53:14Z'
updated_date: '2026-12-16T10:20:05Z'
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
- [ ] #1 The exported, imported and skipped-duplicates counts use plurals resources (English one/other, Hebrew one/two/many/other) and read correctly for 1, 2 and more; lint reports no PluralsCandidate
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Replace events_exported, events_imported and events_import_skipped with plurals (English one/other; Hebrew one/two/many/other with verb agreement: יוצא/יובא אירוע אחד, דולגה כפילות אחת; יוצאו/יובאו שני אירועים, דולגו שתי כפילויות).
2. Add EventsResultText.kt helpers (exportedText, importedText) taking a Context, like SettingsStepperLabels; EventsScreen snackbar and import dialog use them. Composition stays "Imported N events" + optional ", skipped M duplicates".
3. Robolectric tests for 0, 1, 2, 5 in English and Hebrew (0 is reachable: exporting an empty list, importing only duplicates).
4. Build, unit tests, lint (no PluralsCandidate), verifyRoborazziDebug; emulator check in English and Hebrew.
<!-- SECTION:PLAN:END -->
