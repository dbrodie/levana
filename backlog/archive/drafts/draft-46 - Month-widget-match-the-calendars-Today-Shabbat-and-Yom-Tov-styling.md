---
id: DRAFT-46
title: 'Month widget: match the calendar''s Today, Shabbat and Yom Tov styling'
status: Draft
assignee: []
created_date: '2026-12-18T05:44:49Z'
labels:
  - widget
  - design-review
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.4.11. The month widget (`widget/MonthWidget.kt:105-121, 251-280`) says it colours cells "as the calendar", but it still uses the old scheme: today has a primaryContainer fill with a primary number, Shabbat is surfaceContainerHigh, and Yom Tov has no tint. Since TASK-57.4.11 the in-app grid uses a filled primary circle for today, tertiaryContainer 30% for Shabbat and 75% for Yom Tov (`dayCellTint()` in `ui/calendar/MonthGrid.kt`). `HebrewDay.isYomTov` is now available to the widget. Proposal: use the same tints in the widget (Glance ColorProviders built from `dayCellTint` on the light and dark schemes) and a today marker that Glance can draw (e.g. a circular primary background behind the number). Then re-record the `MonthWidgetScreenshotTest` baselines and update the Widgets page 54:73 in Figma. Evidence of the in-app look: /Users/daniel/.paseo/evidence/task-57.4.11/device-en-light-sep-selected-sukkot.png.
<!-- SECTION:DESCRIPTION:END -->
