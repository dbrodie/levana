---
id: TASK-140
title: Flaky CityPickerViewModelTest.aCitySavedWithAMergedIdShowsAsSaved
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T16:20:29Z'
updated_date: '2026-12-23T18:16:26Z'
field_updated_at:
  status: '2026-12-23T18:16:26.160Z'
  assignee: '2026-12-23T17:53:16.009Z'
  content: '2026-12-23T18:16:26.160Z'
labels:
  - tests
  - flaky
dependencies: []
workflow_history:
  - at: '2026-12-23T17:52:58Z'
    status: To Do
  - at: '2026-12-23T17:53:16Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T18:05:11Z'
    checked: {ac: [1, 2]}
  - at: '2026-12-23T18:16:26Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
CI run 51377406060 (master d07a9551, TASK-135 merge) failed only this test, at CityPickerViewModelTest.kt:108 (assertTrue(township.saved)); a re-run of the job passed, and it passed locally. The test saves a location through preferences.addSavedLocation, then immediately calls search("Springfield") and asserts the result shows as saved, without waiting for the view model's saved-ids flow to catch up (the neighbouring test aTapSavesTheCityOnceWithoutSelectingIt uses awaitUntil for this). Proposal: wrap the saved check in awaitUntil { ... .saved } like its neighbour, and look for the same pattern elsewhere in the file.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 aCitySavedWithAMergedIdShowsAsSaved waits for the saved state as its neighbour does, and the rest of CityPickerViewModelTest is checked for the same race
- [x] #2 The test passes 50 repeated runs locally
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. In CityPickerViewModelTest.aCitySavedWithAMergedIdShowsAsSaved, wait (awaitUntil) for the township row to show saved instead of asserting it once: search() only waits for resultsQuery, which can be satisfied by a combine emission that still carries the saved-ids set from before addSavedLocation reached the view model's preferences flow.
2. Check the rest of CityPickerViewModelTest and the other Robolectric view-model tests (await-one-condition-then-assert-another pattern) for the same race; fix any found, test code only.
3. Run CityPickerViewModelTest 50 times (Gradle loop with --tests and --rerun) and record results.
4. Full gate: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug with the daemon registry flag. Record results; commit on the branch.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Cause: search() waits only for resultsQuery == query. The view model combines the results with a saved-ids flow it started on before the test's addSavedLocation, so a combine emission can carry the new query's results with the old (empty) saved set. The test then asserted saved once, at line 108. Fix: awaitUntil { township().saved }, as aTapSavesTheCityOnceWithoutSelectingIt does. Test code only; no product bug (the view model updates correctly once the flow catches up).

Audit: the rest of CityPickerViewModelTest is fine (the other tests either write nothing or already await the saved state). Also checked the other Robolectric view-model tests that use await/settle loops: ZmanToggle, ReactiveCalendarRefresh, CalendarTodayRefresh, MonthCellDeviceEventOrder, CalendarMonthSwipe, DatePickerViewModel, DisplayCityZmanim, Walkthrough, PaneSplit, DayDetailToday, Agenda, IntegrationVerifierSupersededLoad. Most write preferences before building the view model, wait on the asserted value itself, or assert state that comes from the stored preferences. One similar race: ZmanToggleTest asserted the stored and view-model zmanim after a fixed 500 ms settle(). It now waits up to 20 s for both to reach the expected set, then asserts. ReactiveCalendarRefreshTest's read-count asserts follow a fixed-time settle by design (they check that nothing more happens), so they are left as they are, with a draft in backlog/handover/TASK-140.md.

Verification (worktree with the change, on top of e32faf4d):
- CityPickerViewModelTest x50 (separate Gradle runs, --tests ...CityPickerViewModelTest --rerun): 50/50 pass, 4 tests per run. Log: /tmp/task140/loop.log, per-run logs /tmp/task140/run-N.log.
- ZmanToggleTest x20 (--rerun): 20/20 pass.
- Full gate :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug with the daemon registry flag: BUILD SUCCESSFUL; 1427 tests, 9 skipped, 0 failures. Log: /tmp/task140/gate.log.
- Limitation: the original CI failure was not reproduced locally (it passed before the fix too), so the evidence is the 50 clean runs plus the code-path reasoning above.

CI run 51402781093 passed on master (5c701b310449c8ded4379d7168010fa2c2474bfc).
<!-- SECTION:NOTES:END -->
