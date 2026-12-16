---
id: TASK-69
title: >-
  Review the unit and screenshot test suite; remove redundant and unimportant
  tests
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T05:16:41Z'
updated_date: '2026-12-16T05:24:21Z'
labels:
  - chore
  - test
dependencies: []
priority: medium
ordinal: 111000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-16). The suite has grown to about 1,370 test runs (158 test files, ~1,130 @Test methods, 13 screenshot test classes with 484 committed Roborazzi baselines) and the full local gate takes several minutes. Review every test and keep the ones that protect something that matters; remove the rest.

What matters most (keep and strengthen if weak): halachic and calendar correctness (zmanim, candle lighting/havdalah incl. post-midnight cases, holidays and Israel/Diaspora, parasha, molad, Omer, Rosh Chodesh, festival day counts), notification scheduling and reconciliation (time zones, travel, clock changes), data safety (Room/DataStore migrations, contact birthdays, backup), regression tests for past bugs named in their task ids, and one representative screenshot per screen/state that a person would actually look at.

Candidates for removal: tests that duplicate another test's assertions with trivially different inputs; tests of framework or library behaviour rather than ours; tests asserting implementation details (private wiring, exact call counts) that break on harmless refactors without catching bugs; parameterized grids where a few boundary cases would do; screenshot baselines that are combinatorial (every screen x EN/HE x light/dark x sizes) where one or two variants carry the signal; trivially true tests; tests for code that no longer exists. Merging near-duplicates into one clearer test is preferred over deleting coverage.

Rules: never delete a test that is the only coverage of a halachic calculation or of a named past bug without replacing it. Do not weaken assertions to make things pass. Keep store screenshot generation (StoreScreenshotTest) working. Coordinate with TASK-2, which is changing CI in parallel (workflows only); do not edit .github/.

Output: in this task, a table of what was removed or merged, grouped by area, each with a one-line reason; before/after counts (files, @Test methods, test runs, baselines) and before/after wall time of the local gate.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Every test file reviewed; removals and merges recorded in this task with a reason each, grouped by area
- [ ] #2 Halachic/calendar correctness, notification scheduling, data migrations and named past-bug regressions keep coverage
- [ ] #3 Local gate (assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug) passes; before/after test counts and gate time recorded
<!-- AC:END -->
