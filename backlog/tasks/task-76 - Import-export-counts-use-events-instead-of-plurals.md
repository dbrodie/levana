---
id: TASK-76
title: Import/export counts use "event(s)" instead of plurals
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T09:53:14Z'
updated_date: '2026-12-16T10:18:49Z'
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
