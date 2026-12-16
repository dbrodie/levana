---
id: TASK-98
title: Six orphan event-reminder screenshot baselines are never recorded or verified
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T11:17:40Z'
updated_date: '2026-12-16T22:32:46Z'
labels:
  - testing
  - screenshots
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found while merging master into TASK-57.19 and re-recording all Roborazzi baselines.
`app/src/test/screenshots/event_reminder_{on,settings_off,time_dialog}_{en_dark,he_light}.png` were committed by TASK-10 (13d5d2d). TASK-69 later limited `ScreenshotHarness.BASELINE_VARIANTS` to EN_LIGHT and HE_DARK, so no test writes or verifies these six files any more. `recordRoborazziDebug` leaves them alone, and they still show the old hand-picked colours (dark surface #131517) after the TASK-57.19 scheme change, so they misrepresent the app.
Proposal: delete the six orphan PNGs, and add a check (e.g. a unit test or Gradle task) that fails when `app/src/test/screenshots` holds a baseline that no test produces.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The six orphan baselines (and any other baseline no test produces) are deleted
- [x] #2 verifyRoborazziDebug fails when app/src/test/screenshots holds a baseline no test produces, and passes otherwise
- [x] #3 Remaining baselines are unchanged
- [x] #4 AGENTS.md gate and :app:verifyRoborazziDebug pass
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Find orphans: run :app:verifyRoborazziDebug and compare the golden files in build/test-results/roborazzi/debug/results-summary.json with app/src/test/screenshots (done: exactly the six event_reminder_*_{en_dark,he_light}.png; 246 produced, 252 present).
2. Delete the six PNGs.
3. Add a Gradle task checkScreenshotBaselines in app/build.gradle.kts, run as a finalizer of verifyRoborazziDebug: it fails when a PNG in src/test/screenshots is not a golden file in Roborazzi's results summary. Skipped when the run is filtered with --tests (a partial run would report false orphans). Chosen over a unit test because only Roborazzi's own summary knows every image every test produced (names are built at runtime), and it needs no change to any test or harness.
4. Document it in specs/ARCHITECTURE_SPEC.md (Verification) and AGENTS.md if needed.
5. Verify: gate + verifyRoborazziDebug passes; planted orphan fails the check; remaining baselines unchanged (git diff shows only deletions).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit 20fa5e41 (gate and verify ran on that tree before committing; only docs changed after the last Gradle edit, and none after the runs).

Orphans: a full verifyRoborazziDebug on the base commit compared 246 images (app/build/test-results/roborazzi/debug/results-summary.json); app/src/test/screenshots held 252. The difference is exactly the six event_reminder_{on,settings_off,time_dialog}_{en_dark,he_light}.png, now deleted. No other orphans (the two walkthrough_next_scroll_large_font_* files without a variant suffix are produced by WalkthroughNextScrollTest).

Check: Gradle task checkScreenshotBaselines (app/build.gradle.kts), finalizer of verifyRoborazziDebug. It reads Roborazzi's results summary and fails on any PNG in the baselines that no test captured. Chosen over a unit test because baseline names are built at runtime by the tests, and only Roborazzi's summary of a full run lists them all; no test or harness change needed. Skipped when --tests filters the run (a partial run would report false orphans). Not attached to recordRoborazziDebug, whose documented use is filtered (--tests '*.screenshots.*') and audit mode writes elsewhere.

Results:
- Planted orphan (copy of app_add_event_en_light.png as zz_planted_orphan_en_light.png): verifyRoborazziDebug exit 1, checkScreenshotBaselines FAILED listing only that file. Evidence: /Users/daniel/.paseo/evidence/task-98/verify-planted-orphan.log
- Without it: verifyRoborazziDebug exit 0, checkScreenshotBaselines ran, summary total 246 unchanged 246. Evidence: verify-after.log
- --tests '*.EventReminderScreenshotTest': check SKIPPED, exit 0. Evidence: verify-filtered.log
- AGENTS.md gate (assembleDebug testDebugUnitTest lintDebug): BUILD SUCCESSFUL. Evidence: gate.log
- Remaining baselines unchanged: the commit's only changes under app/src/test/screenshots are the six deletions (git diff --stat: 0 insertions/deletions on other files).

Pitfall found (in handover file, spec and error message): Roborazzi copies app/build/intermediates/roborazzi back into the baselines, so the six deleted files reappeared after the first verify run until removed from intermediates too. The coordinator's checkout may need the same: rm the six files from app/build/intermediates/roborazzi (or clean) if they reappear.

CI run 49918522827 passed on master (9bcc8e13fea827151ddb4c161a93201a60539df0).
<!-- SECTION:NOTES:END -->
