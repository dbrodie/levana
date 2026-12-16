---
id: TASK-98
title: Six orphan event-reminder screenshot baselines are never recorded or verified
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T11:17:40Z'
updated_date: '2026-12-16T21:51:00Z'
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
