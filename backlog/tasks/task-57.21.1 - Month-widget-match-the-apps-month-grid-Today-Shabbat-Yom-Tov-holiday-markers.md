---
id: TASK-57.21.1
title: >-
  Month widget: match the app's month grid (Today, Shabbat, Yom Tov, holiday
  markers)
status: To Do
assignee: []
created_date: '2026-12-18T06:51:24Z'
labels:
  - widget
  - design-review
dependencies: []
parent_task_id: TASK-57.21
ordinal: 128000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner (2026-12-18): fold W3 and DRAFT-46 into one subtask of TASK-57.21. Not started yet.

From TASK-57.21 W3: no holiday/Shabbat markers, no event dots, no today header (the mixed-script header was fixed separately in TASK-57.8/57.24; check).

From DRAFT-46 (archived into this task):
Found in TASK-57.4.11. The month widget (`widget/MonthWidget.kt:105-121, 251-280`) says it colours cells "as the calendar", but it still uses the old scheme: today has a primaryContainer fill with a primary number, Shabbat is surfaceContainerHigh, and Yom Tov has no tint. Since TASK-57.4.11 the in-app grid uses a filled primary circle for today, tertiaryContainer 30% for Shabbat and 75% for Yom Tov (`dayCellTint()` in `ui/calendar/MonthGrid.kt`). `HebrewDay.isYomTov` is now available to the widget. Proposal: use the same tints in the widget (Glance ColorProviders built from `dayCellTint` on the light and dark schemes) and a today marker that Glance can draw (e.g. a circular primary background behind the number). Then re-record the `MonthWidgetScreenshotTest` baselines and update the Widgets page 54:73 in Figma. Evidence of the in-app look: /Users/daniel/.paseo/evidence/task-57.4.11/device-en-light-sep-selected-sukkot.png.

Process: design first against specs/DESIGN.md, 2–3 options rendered with `scripts/dayinfo --render widgets` (or the widget screenshot tests), the owner picks via AskUserQuestion, then implement. Re-record the widget screenshot baselines, run the full gate, and verify on one emulator with the widget placed on the home screen (EN + HE, light/dark). Label store-listing if the widget appears in store screenshots or the walkthrough.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Today, Shabbat and Yom Tov cells look like the in-app month grid (TASK-57.4.11), light/dark, EN+HE
- [ ] #2 Holiday and event markers chosen by the owner are shown
- [ ] #3 Checked against specs/DESIGN.md with renders; baselines re-recorded
<!-- AC:END -->
