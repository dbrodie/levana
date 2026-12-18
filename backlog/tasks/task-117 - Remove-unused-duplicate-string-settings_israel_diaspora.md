---
id: TASK-117
title: Remove unused duplicate string settings_israel_diaspora
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T19:21:41Z'
updated_date: '2026-12-18T08:37:42Z'
labels:
  - cleanup
  - strings
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
`app/src/main/res/values/strings.xml` and `values-iw/strings.xml` define `settings_israel_diaspora` ("Israel / Diaspora"), which no code uses. Settings uses `settings_israel_diaspora_label` from `ancillary_design_strings.xml` instead. TASK-57.4.1 removed the matching unused subtitle `settings_israel_desc`, which had stale text, but left this label alone to stay in scope. Proposal: delete it, and check `strings.xml` for other unused strings that duplicate the `ancillary_design_strings.xml` ones (lint did not flag these). Found during TASK-57.4.1.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 settings_israel_diaspora removed (EN+HE); other unused strings that duplicate ancillary_design_strings.xml found and removed, listed in the notes
- [x] #2 Full gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Delete settings_israel_diaspora from values/strings.xml and values-iw/strings.xml.
2. Script: list every <string>/<plurals>/<string-array> name in res/values*/; for each, search all repo sources outside res/values* (app/src main+test+androidTest Kotlin/Java/XML, manifest, widget/notification code, buildSrc/scripts/fastlane generators) for R.string.<name>, R.plurals.<name>, R.array.<name>, @string/<name>, @plurals/<name>, @array/<name> and the bare name (catches reflection/getIdentifier/string-built names). Also check values XML for @string/<name> aliases.
3. Delete only names with zero hits anywhere (EN+HE in step); inspect any dynamic lookup (getIdentifier) first.
4. Full gate: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug. No emulator (resource-only change).
5. Record each deleted string and evidence in notes; discoveries in backlog/handover/TASK-117.md.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-18: do it.

Tested commit: 70ee7a28 (branch task-117-unused-strings).

Removed 28 strings, EN (values/) and HE (values-iw/) both, 56 lines:
- strings.xml: settings_israel_diaspora, welcome_message, previous_month, next_month, show_zmanim, candle_lighting_hebrew, havdalah_hebrew, parsha, settings_location, settings_change, settings_in_israel, settings_modern_israeli, settings_modern_israeli_desc, settings_show_on_calendar, settings_hebrew_primary, settings_hebrew_primary_desc, settings_enable_hebrew, settings_candle_lighting, settings_candle_lighting_desc, change_location (also the comment <!-- Calendar -->, left with nothing under it)
- ancillary_design_strings.xml: birthday_date_title, event_add_title, event_edit_title
- calendar_design_strings.xml: calendar_quick_netz, calendar_quick_shkia, calendar_quick_tzeit, calendar_show_details
- day_sheet_strings.xml: sheet_tzeit
Most of strings.xml's removed settings strings were old copies of the newer *_label/*_description strings used now (settings_location_label, settings_modern_holidays_*, settings_candle_offset_*, date_picker_previous/next_month).

How I checked:
1. Listed all 496 <string>/<plurals>/<string-array> names in res/values/*.xml.
2. Searched all git-tracked files except res/values*/, backlog/, specs/, docs/, design-reference/ and binaries (570 files: app main+test Kotlin, manifest, res/xml, layout, widget, notification and tile code, build scripts, scripts/ including store-screenshots.sh and the generators, fastlane/). First pass: the name as a whole word, plus @string/@plurals/@array aliases inside values XML. 27 names had no hits at all.
3. Second pass, strict: every R.(string|plurals|array).<name> and @(string|plurals|array)/<name> in those files and in values XML. Only one more name had no strict reference: parsha. Its whole-word hits are all Kotlin identifiers (CalendarRepository, AgendaItem, DayInfo, HebrewDateText, CalendarScreen). Lint's UnusedResources flagged R.string.parsha too.
4. No dynamic lookups: no Resources.getIdentifier anywhere in tracked code. No tools:keep or keep.xml.
5. Every removed name existed in both locales. After the removal values/ and values-iw/ have the same 468 names (comm shows no difference).

Gate on 70ee7a28's tree: set -a && . ./.env && set +a && ./gradlew -Dorg.gradle.daemon.registry.base=$PWD/.gradle/daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug -> BUILD SUCCESSFUL. Unit tests: 1249 run, 8 skipped, 0 failures, 0 errors. verifyRoborazziDebug passed (no screenshot changes). lintDebug: no UnusedResources left (it showed 1, parsha, before parsha was removed). Its other warnings were already there before this change. Log: /tmp/t117/gate.log.
No emulator: only unreferenced resources were removed, so nothing visible on a device changes. Release/R8 builds not run (assembleDebug only).
Handover: backlog/handover/TASK-117.md, 1 draft (why lint's UnusedResources missed these strings).

CI run 50257599284 passed on master (722f3dafb5eb2ebe5a13acb9237f3a197faca550).
<!-- SECTION:NOTES:END -->
