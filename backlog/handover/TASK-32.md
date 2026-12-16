## Draft: Import/export counts use "event(s)" instead of plurals
labels: i18n, events

Found during TASK-32 (lint run on 739017a). Lint still reports three PluralsCandidate warnings in `app/src/main/res/values/localized_ui_strings.xml`:

- `events_exported` — "Exported %1$d event(s)" (line 22)
- `events_imported` — "Imported %1$d event(s)" (line 28)
- `events_import_skipped` — ", skipped %1$d duplicate(s)" (line 29)

Repro: `./gradlew :app:lintDebug`, then grep `PluralsCandidate` in `app/build/reports/lint-results-debug.txt`.

Proposal: turn them into plurals resources (English one/other; Hebrew one/two/many/other, as TASK-10 and TASK-32 did) and use `getQuantityString` where they are shown. Check the Hebrew strings too.
