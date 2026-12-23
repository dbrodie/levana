---
id: DRAFT-80
title: ReactiveCalendarRefreshTest counts reads after a fixed-time settle
status: Draft
assignee: []
created_date: '2026-12-23T18:05:43Z'
labels:
  - tests
  - flaky
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found while auditing view-model tests for TASK-140. `ReactiveCalendarRefreshTest`'s burst test (`a burst of changes reloads once and a reload triggers no further reloads`) calls `settle()`, which advances the main looper by 5 × the debounce with 5 ms real sleeps, and then asserts exact DAO read counts (`assertEquals(4, perRefresh)`). If a load runs off the main thread and is slower than that window on a loaded CI runner, the count for one refresh could spill into the next measurement. It has not failed so far, and it can't simply wait on a condition, because the test checks that nothing more happens. Left alone in TASK-140, which changed only tests that wait for a condition that will come true. Proposal: only if it ever flakes, wait until the expected count is reached and then settle once more to check that no further reads come.
<!-- SECTION:DESCRIPTION:END -->
