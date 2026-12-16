---
id: DRAFT-55
title: >-
  Tests for untested machines: day-panel tick, update check, widget settings,
  tile
status: Draft
assignee: []
created_date: '2026-12-16T13:25:58Z'
labels:
  - state-machine
  - test
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machines: day panel tick (review §4 M16), update check (M13), widgets and tile (M11).

Problem: these machines work and are simple, but their transitions have no tests.
- Day panel: the Next/Past/Tonight tick (`ui/daydetail/DayDetailViewModel.kt:46-53,186-217`). `DayDetailTodayTest` checks static marks only.
- Update check: `UpdateChecker.isNewerVersion` and the notify-once gate (`update/UpdateChecker.kt:66-79`, `update/UpdateCheckWorker.kt:24-51`). Only `UpdateSourceTest` exists.
- Widgets: which settings trigger a redraw (`widget/WidgetRefreshing.kt:32-59`).
- Quick tile: its contents (`quicktile/HebrewDateTileService.kt:35-72`).

Proposal: tests only, no behaviour change.
- Day panel: with a controllable clock and dispatcher, the boundary passing while resumed re-marks once; pause cancels the wait; resume after the boundary reloads once; a non-today date schedules nothing.
- `isNewerVersion`: `0.9.9` < `0.10.0`, equal, `-dev` suffixes, malformed tags.
- Update worker: posts once per version, retries next run when posting fails, skips non-GitHub sources.
- `widgetSettingsChanges`: each widget setting emits, an unrelated setting doesn't (and, after the refresh-keys draft, jitter doesn't).
- Tile: label and subtitle for a holiday, Rosh Chodesh and a plain day.

Review: specs/reviews/2026-12-16-state-machines.md §4 M11, M13, M16, §6.
<!-- SECTION:DESCRIPTION:END -->
