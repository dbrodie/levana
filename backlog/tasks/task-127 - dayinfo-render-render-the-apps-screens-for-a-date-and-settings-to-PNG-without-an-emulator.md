---
id: TASK-127
title: >-
  dayinfo --render: render the app's screens for a date and settings to PNG
  without an emulator
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T14:20:53Z'
updated_date: '2026-12-21T14:53:19Z'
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
- [x] #1 scripts/dayinfo --render daysheet,month,agenda,zmanim writes PNGs of the real screens for the date, city and settings given, in English and Hebrew
- [x] #2 Every existing dayinfo location and settings option applies to the rendered screens
- [x] #3 PNGs go to an output directory outside src; paths are printed; nothing is committed
- [x] #4 Roborazzi baselines, verifyRoborazziDebug and checkScreenshotBaselines are unaffected; a plain testDebugUnitTest renders nothing
- [x] #5 README Day info documents --render with an example; the run time is measured and noted
- [x] #6 Verified against existing baselines for 2026-12-25 Jerusalem (en and he) and one --set variation; full gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. ScreenshotHarness: small hooks only — open `today` (clock date/time), launch() closes a previous scenario, captureFile() takes RoborazziOptions (default unchanged).
2. tools/DayInfoScreens.kt: render options (--render, --out, --render-only, --theme, --size, --font-scale, --time) split off before parseDayInfoOptions, so dayinfo's parser and --batch stay as they are.
3. tools/DayInfoRender (ParameterizedRobolectricTestRunner, extends ScreenshotTest): parameters read from the levana.dayinfo args file (one job per --render line and date; batch lines too); none without the property, so plain testDebugUnitTest/verify/record run nothing. Device zone = dayinfo device's zone, clock = the date at noon (or --time), preferences written field by field through PreferencesRepository and read back to fail loudly on any field it can't apply; events inserted into the harness DB; 12/24 h via Settings.System.
4. Screens: month (calendar launch, date = today selected), daysheet-peek + daysheet (expanded), agenda (drawer), zmanim (deep link). Capture with RoborazziOptions(Record, no-op reporter) to absolute paths in --out (default app/build/dayinfo), so nothing reaches baselines or the results summary. Paths written to rendered.txt.
5. scripts/dayinfo: run both classes, print report then rendered paths, tolerate a failing render.
6. Unit test for option splitting; README; measure run times; verify against 2026-12-25 Jerusalem en/he baselines and --offset 40; full gate incl. verifyRoborazziDebug.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Built
- `scripts/dayinfo … --render SCREENS [--out DIR] [--render-only] [--theme light|dark] [--size phone|tablet|foldable|<FoldableSize>|WxH] [--font-scale N] [--time HH:MM]`. SCREENS: `month`, `daysheet` (writes `daysheet-peek` and the expanded `daysheet`; a window without the expand button writes only `daysheet`), `agenda`, `zmanim`, `widgets`, `all`.
- `tools/DayInfoRender.kt`: a `ParameterizedRobolectricTestRunner` subclass of `ScreenshotTest`. Its parameters come from the `levana.dayinfo` args file (`renderJobs`): one job per date of FROM..TO per run or `--batch` line with `--render`. With no property there are no parameters, so a plain `testDebugUnitTest`, `verifyRoborazziDebug` and `recordRoborazziDebug` run nothing from it (no results file at all).
- The device: time zone of dayinfo's device position (city, or `--device-city`), clock fixed at the date at noon (`--time`), a location fix there named in en/he from the bundled city, `--device-city`'s selected city saved as the picker saves it, every other `UserPreferences` field written through its `PreferencesRepository` setter. The stored preferences are read back and compared with dayinfo's (`settingLines`), so a new field it can't store fails the render loudly instead of being dropped. Israel auto-detect is the app's own (device zone). `--clock` via `Settings.System.TIME_12_24`, `--events` into the harness DB, `--lang`/`--theme` via the harness variant, `--size`/`--font-scale` via the harness constructor.
- Images are written with `RoborazziOptions(taskType = Record)` and a no-op `CaptureResultReporter`, to absolute paths under `--out` (default `app/build/dayinfo/`): nothing reaches `src/test/screenshots`, `build/intermediates/roborazzi` or `test-results/roborazzi` (checked: no files written there by any render run).
- `tools/DayInfoRenderOptions.kt`: render options are split off before `parseDayInfoOptions`, so the parser, `--batch` and the text report are unchanged; render options given beside `--batch` apply to every line. Report and render run in the same Gradle invocation; the script prints the report, then "Rendered:" and the paths, and still prints them if a render fails.
- Harness hooks only (ScreenshotHarness.kt): `open val now` (was hard-coded noon on TODAY), `launch()` closes a previous scenario, `captureFile(path, options?)` (no options = unchanged behaviour).
- Widgets: `widgets` renders the Month widget (FULL and COMPACT) through `GlanceAppWidget.compose`, i.e. the widget's real `provideGlance` with Koin, DataStore preferences and the fixed device clock. Left out: the Zmanim widget (its rows are a Glance LazyColumn = RemoteViews collection, which Robolectric leaves empty: header only) and the Today widget (its layout depends on the launcher's cell size; at its 250×110 dp FULL breakpoint the content is clipped, at 250×200 it fits). Both in backlog/handover/TASK-127.md.

## Verification (tested on the working tree that is committed as the task commit)
- Exact comparison with baselines, in the baseline configuration (device in New York at noon 2026-11-17, Jerusalem = Location.JERUSALEM selected; `--location "31.7683,35.2137,754,Asia/Jerusalem,Jerusalem|Israel" --device-city "New York"`, `--clock 12` for en-US): month vs `app_calendar_en_light`/`app_calendar_he_dark` and zmanim vs `app_zmanim_en_light`/`app_zmanim_he_dark`: **0 differing pixels** in all four. Month widget for 2026-10-29 Jerusalem vs `widget_month_{full,compact}_{en_light,he_dark}`: **0 differing pixels** in all four. (With dayinfo's default 24-hour clock the en images differ only in the time texts, as expected.) Renders: /tmp/task-127/batch/b01_*, b02_*, /tmp/task-127/widgets/b0*_widget-month*; compare tool /tmp/task-127/cmp/Cmp.java.
- 2026-12-25 Jerusalem, `daysheet,month,zmanim`, en, he and he dark: /tmp/task-127/batch/b03_* (en), b04_* (he), b05_* (he dark). Reviewed: Friday 15 Tevet 5787, Shabbat card with Parashat Vayechi, candle lighting 16:23, netz 06:36, shkia 16:41 ("Next"), tzeit 17:21, Hebrew RTL layout; these match `scripts/dayinfo 2026-12-25 --city Jerusalem`.
- `--offset 40`: /tmp/task-127/batch/b06_daysheet_2026-12-25_jerusalem_en.png — the Shabbat card's candle lighting moves from 16:23 to 16:01.
- Other options: /tmp/task-127/batch2/ — a 2-date range in New York with `--clock 12 --events` (yahrzeit "Moshe ben Avraham" on 16 Tevet shows on 12-26, 12-hour times), `--city London --device-city "New York" --size tablet` (800×1280, London times), `--size fold8_cover --font-scale 2`, `--time 18:30 --theme dark` (Tonight: Shabbat card, no "Next" chip). Bad `--render` value and unknown city are reported in the text output; the run still exits 0.
- Run times (this Mac, Gradle daemon warm, no recompile): text report only 3.5 s; `--render all` one date (7 PNGs) 8.6 s; a 7-day range with all screens (49 PNGs) 22.5 s; `--render all` with a cold daemon 13.7 s. A run after a source change adds the test compile (~15–25 s).
- Full gate `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` (+ `checkScreenshotBaselines`): BUILD SUCCESSFUL in 2m 29s; `git status` shows no change under app/src/test/screenshots; no DayInfoRender test results in the plain run; the Roborazzi results summary lists only baseline paths.
- New unit tests: DayInfoRenderOptionsTest (8 tests: option splitting, sizes, bad values, batch defaults, ranges, jobs from the args file).

CI run 50825802829 passed on master (b7ec0490d0dce16021eb3d86392cf6a85d646ae6).
<!-- SECTION:NOTES:END -->
