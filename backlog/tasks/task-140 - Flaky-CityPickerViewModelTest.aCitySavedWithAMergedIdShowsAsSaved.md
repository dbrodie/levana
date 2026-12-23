---
id: TASK-140
title: Flaky CityPickerViewModelTest.aCitySavedWithAMergedIdShowsAsSaved
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T16:20:29Z'
updated_date: '2026-12-23T17:53:16Z'
field_updated_at:
  content: '2026-12-23T17:53:11.134Z'
  status: '2026-12-23T17:53:16.009Z'
  assignee: '2026-12-23T17:53:16.009Z'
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
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
CI run 51377406060 (master d07a9551, TASK-135 merge) failed only this test, at CityPickerViewModelTest.kt:108 (assertTrue(township.saved)); a re-run of the job passed, and it passed locally. The test saves a location through preferences.addSavedLocation, then immediately calls search("Springfield") and asserts the result shows as saved, without waiting for the view model's saved-ids flow to catch up (the neighbouring test aTapSavesTheCityOnceWithoutSelectingIt uses awaitUntil for this). Proposal: wrap the saved check in awaitUntil { ... .saved } like its neighbour, and look for the same pattern elsewhere in the file.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 aCitySavedWithAMergedIdShowsAsSaved waits for the saved state as its neighbour does, and the rest of CityPickerViewModelTest is checked for the same race
- [ ] #2 The test passes 50 repeated runs locally
<!-- AC:END -->
