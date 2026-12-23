---
id: DRAFT-80
title: Flaky CityPickerViewModelTest.aCitySavedWithAMergedIdShowsAsSaved
status: Draft
assignee: []
created_date: '2026-12-23T16:20:29Z'
labels:
  - tests
  - flaky
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
CI run 51377406060 (master d07a9551, TASK-135 merge) failed only this test, at CityPickerViewModelTest.kt:108 (assertTrue(township.saved)); a re-run of the job passed, and it passed locally. The test saves a location through preferences.addSavedLocation, then immediately calls search("Springfield") and asserts the result shows as saved, without waiting for the view model's saved-ids flow to catch up (the neighbouring test aTapSavesTheCityOnceWithoutSelectingIt uses awaitUntil for this). Proposal: wrap the saved check in awaitUntil { ... .saved } like its neighbour, and look for the same pattern elsewhere in the file.
<!-- SECTION:DESCRIPTION:END -->
