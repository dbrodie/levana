---
id: DRAFT-34
title: A superseded city search keeps running to the end
status: Draft
assignee: []
created_date: '2026-12-16T12:14:58Z'
labels:
  - performance
  - city-picker
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The picker cancels stale searches with mapLatest, but `CityTable.search` never checks for cancellation, so a superseded scan of the 71,715 keys runs to completion on Dispatchers.Default (release build: median 22 ms, p90 97 ms, max 287 ms per keystroke; `keystroke-timings-release.txt`). Results stay correct, but fast typing on a slow phone does wasted work. Found in TASK-57.17.

Proposal: call `ensureActive()` (or check a cancellation flag) every few thousand keys in the scan.
<!-- SECTION:DESCRIPTION:END -->
