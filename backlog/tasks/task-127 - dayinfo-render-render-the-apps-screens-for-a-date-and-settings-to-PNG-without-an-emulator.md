---
id: TASK-127
title: >-
  dayinfo --render: render the app's screens for a date and settings to PNG
  without an emulator
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T14:20:53Z'
labels:
  - tooling
  - testing
  - screenshots
dependencies: []
priority: high
ordinal: 144000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-21). Agents boot an emulator to see what a screen looks like for a given date and settings. That's slow and heavy on memory, and Roborazzi with Robolectric native graphics already renders the real Compose UI on the JVM (254 baselines in `app/src/test/screenshots/`). Give `scripts/dayinfo` a render mode, so anyone can see what a user sees on any date, in any city and under any settings, with no emulator and no test to write.

## What to build
- `scripts/dayinfo DATE [TO] … --render SCREENS [--out DIR]`, where SCREENS is a comma list. At least:
  - `daysheet`: the day panel, collapsed and expanded if the harness supports both
  - `month`: the month screen with the date's month and the date selected
  - `agenda`: starting at the date
  - `zmanim`: the full Zmanim screen for the date
- The existing location and settings options apply to the rendered screens exactly as to the text report: `--city`, `--location`, `--israel`/`--diaspora`, `--offset`, `--lang en|he`, `--clock 12|24`, `--set field=value`, `--settings FILE` and `--events FILE.json`.
- Optional:
  - `--theme light|dark`
  - `--size phone|foldable|tablet`, or a width and height in dp, reusing `FoldableSize` and the existing device qualifiers
  - `widgets`, if the Glance or RemoteViews widgets can be rendered faithfully on the JVM. If they can't, say so in the notes and leave them out.
- Output: PNG files in `--out` (default `build/dayinfo/`, outside `src`, never committed), named `<screen>_<date>_<city>_<lang>.png`. The command prints their paths. The text report still prints unless `--render-only` is given.
- Reuse the existing screenshot harness (`app/src/test/.../screenshots/ScreenshotHarness.kt` and helpers) and the dayinfo plumbing (`tools/DayInfoReport.kt`, `DayInfoTool.kt`, the `levana.dayinfo` Gradle property in `app/build.gradle.kts`). Don't make a second copy of either.
- The render must not touch the Roborazzi baselines. It must not be picked up by `verifyRoborazziDebug` or `recordRoborazziDebug`, and must not change the `checkScreenshotBaselines` results. A plain `testDebugUnitTest` must not render anything.
- Keep the time per run reasonable, close to today's ~50 s for a single date. Measure it and note it.
- README "Day info": document `--render` with one example.

## Base
The TASK-121 Fable reviewer improved dayinfo (`--device-city`/`--device-location`, `--seconds`, `--brief`, `--batch`, `--find-city`; commit 04d92076 on `task-121-review-fable`). The coordinator merges that to master first. Build on top of it, and make `--render` work with `--batch` if that's cheap.

## Verification
- Render 2026-12-25 Jerusalem `daysheet,month,zmanim` in `--lang en` and `--lang he`, and compare with the matching Roborazzi baselines and what the app shows. Attach the PNG paths in the notes.
- Render one `--set` variation, e.g. `--offset 40`, and show that the Shabbat card changes.
- The full gate passes with the baselines unchanged.

No emulator is needed for this task.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 scripts/dayinfo --render daysheet,month,agenda,zmanim writes PNGs of the real screens for the date, city and settings given, in English and Hebrew
- [ ] #2 Every existing dayinfo location and settings option applies to the rendered screens
- [ ] #3 PNGs go to an output directory outside src; paths are printed; nothing is committed
- [ ] #4 Roborazzi baselines, verifyRoborazziDebug and checkScreenshotBaselines are unaffected; a plain testDebugUnitTest renders nothing
- [ ] #5 README Day info documents --render with an example; the run time is measured and noted
- [ ] #6 Verified against existing baselines for 2026-12-25 Jerusalem (en and he) and one --set variation; full gate passes
<!-- AC:END -->
