---
id: TASK-143
title: Candle-lighting customs list on its own page, as a table
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T20:09:38Z'
updated_date: '2026-12-23T21:03:57Z'
field_updated_at:
  status: '2026-12-23T21:03:57.413Z'
  assignee: '2026-12-23T20:09:39.097Z'
  content: '2026-12-23T21:03:57.413Z'
labels:
  - settings
  - candle-lighting
  - design
dependencies: []
priority: medium
ordinal: 158000
workflow_history:
  - at: '2026-12-23T20:09:38Z'
    status: To Do
  - at: '2026-12-23T20:09:39Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T21:03:57Z'
    from: In Progress
    status: Done
    checked: {ac: [1, 2, 3]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-23), with a phone screenshot of Settings → Candle lighting time: the dialog shows 'Follow local custom' / 'A fixed number of minutes' and below them the whole customs list (40 min at the city's height: Jerusalem, Beitar Illit, …; 40 at sea level: Petah Tikva; 30: Haifa, the Krayot, …; 22: Tel Aviv, …; 20: the rest of Israel; 18: the Diaspora) as bold headings with comma lists. The owner finds it looks horrible.

Wanted: the dialog keeps only the choice (and the fixed-minutes stepper), with a link/row such as 'See each city's custom' that opens a sub page. The sub page shows the customs as a table: minutes, counted from (city's height or sea level), and the places; readable in Hebrew (RTL) and at 200% font. The data comes from the same source the engine uses (CandleLightingCustoms), not a second copy. Consider showing which custom applies to the user's selected city. Design against specs/DESIGN.md; the same page could be reachable from the walkthrough's candle-lighting mention if one exists (check, don't add one otherwise).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The candle-lighting dialog no longer lists the customs; it has an entry to a customs page
- [x] #2 The customs page shows a table (minutes, basis, places) built from CandleLightingCustoms, in EN and HE, light and dark, with nothing cut off at 200% font
- [x] #3 Roborazzi baselines for the dialog and the new page, checked against DESIGN.md; the gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Dialog (ui/settings/SettingsDialogs.kt): drop CandleLightingCustomsTable. Under "Follow local custom" show one secondary line (bodyMedium onSurfaceVariant) with the custom of the selected city, and a text-button row "See each city's custom" that closes the dialog (without applying) and opens the page. Keep the fixed-minutes branch (slider, basis radios, height note) as it is.
2. Route + page: CandleLightingCustomsRoute (Routes.kt), its top-bar title in TopBarTitles.kt ("Candle lighting customs" / "מנהגי הדלקת נרות"), a composable in LevanaNavHost. New ui/settings/CandleLightingCustomsScreen.kt: reads the selected city from SettingsViewModel (as HalachicTimesSettingsScreen does); stateless CandleLightingCustomsContent(city) for the screenshot test.
3. Page layout (DESIGN.md: method-details page as the sibling): background, contentWidth, 16dp padding. An explanation paragraph; a card "Your city" with the city's custom (CandleLightingCustoms.customFor(city)): "Jerusalem: 40 min before sunset at the city's height". Then the table in a surfaceContainer card (shapes.medium): header row (labelMedium Bold primary: Minutes · Sunset · Places), one row per (minutes, basis) group in CandleLightingCustom order, divided by outlineVariant: minutes (titleMedium), sunset basis (bodyMedium onSurfaceVariant: "City's height" / "Sea level"), places one per line (bodyMedium). The selected city's custom is marked in primary SemiBold. Rows are merged semantics nodes.
4. Narrow/large font: the column widths are measured (TextMeasurer, so they follow the font scale); when the widest place name doesn't fit beside the minutes and sunset columns (360dp at 200%, the Fold cover), each group stacks: "40 min · City's height" on its first line, its places below, the same order and styles (DESIGN: a title that doesn't fit beside its content goes above it).
5. Data: groups built from CandleLightingCustom.entries (groupBy minutes+basis), names through candleLightingCustomName; no copy of the table. Remove settings_candle_lighting_group if unused; new strings in values and values-iw.
6. Walkthrough: checked; it has no candle-lighting custom choice or explanation (only body text mentioning candle lighting), so no link there.
7. Tests: SettingsScreenshotTest records the dialog (local custom) and opens the page from its link (settings_candle_lighting_customs), back to Settings; a CandleLightingCustomsScreenshotTest renders the whole page (tall window, as MethodDetailsScreenshotTest) for Jerusalem and a Diaspora city, with the audit hooks for 200% / fold8_cover. A unit test that the page's groups cover every CandleLightingCustom once, in order.
8. Verify: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug; 200% renders (audit fontScale=2, default and fold8_cover sizes) outside the worktree; EN light / HE dark renders of dialog and page to /tmp/task-143/renders for the coordinator before finalising.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Progress (2026-12-23):
- First design (a row per minutes-and-sunset group with its places listed) was rejected by the owner: "The noun is the place, not the minutes". Redesigned as one row per place, with the columns Place | Minutes | Sunset. Places sort alphabetically in the app language (Collator for the current locale), and the rest of Israel and then the Diaspora come last. The selected city is shown in primary, and the "Your city" card stays. When the columns don't fit, each row's minutes and sunset go on a line under the place.
- Dialog: the list is gone. The "Follow local custom" row's second line gives the selected city's custom, and a "See each city's custom" link opens the page (CandleLightingCustomsRoute).
- Settings row summary (coordinator's request): "Local custom: <city>, N min before sunset <sunset>". The old summary listed all five customs.
- Walkthrough checked: it has no candle-lighting choice or explanation, so there is no link from it.
- Renders: /tmp/task-143/renders/{before,after,after2}. after2 is the current page design: EN light and HE dark at 393dp, plus 200% at 360, 393 and 475dp.

Owner and coordinator decisions: the per-place table is approved. "The Krayot" / "הקריות" are renamed to "Krayot" / "קריות", so they sort under K / ק; the customs table is the string's only use.
Verification (per-place table, before the 18-minute change):
- `./gradlew -Dorg.gradle.daemon.registry.base=... :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` gave BUILD SUCCESSFUL. The log is /tmp/task-143/gate.log.
- Baselines: new candle_customs_{jerusalem,new_york}_{en_light,he_dark} (the whole page) and settings_candle_lighting_customs_* (opened from the dialog link). Re-recorded: the settings_dialog_candle_lighting* dialogs and the Settings screens whose candle-lighting summary is shorter (settings_main_1/2, appearance, israel_mode dialog, foldable_settings_*). Every other baseline is unchanged.
- 200% font: /tmp/task-143/audit2-200, at 360, 393 and 475dp in all four variants. Each row puts its minutes and sunset under the place, and no text is cut off. 100% at 360dp (/tmp/task-143/audit2-100) shows the full table. The 200% dialog is in /tmp/task-143/audit-200-dialog{,-cover}.
- Checked against DESIGN.md: theme roles only (primary for the user's city and the headers, onSurfaceVariant for secondary text, outlineVariant for dividers), a surfaceContainer card with shapes.medium as on the method details page, and sizes on the type scale. Hebrew is fully mirrored. DESIGN.md Layout gains a "Tables" bullet.

Owner decision (2026-12-23): the default for the rest of Israel (Israeli places with no custom of their own) is 18 minutes, not 20. The sources (TASK-132: the Ministry of Religious Services' Be'er Sheva times) say 20; the owner chose 18. Jerusalem 40, Petah Tikva 40, Haifa/Krayot and the other 30s, Tel Aviv and the other 22s, and the Diaspora's 18 are unchanged.
- Single source: `CandleLightingCustom.ISRAEL(18)` in domain/candle/CandleLightingCustoms.kt. The table, the dialog's and Settings' city line, reminders, widgets and dayinfo all read it.
- Stored data: for the local custom, preferences store only the mode (`candle_lighting_mode = LOCAL_CUSTOM`), never the resolved minutes, so users on the default move to 18 automatically. A user who explicitly chose a fixed number (Own, e.g. 20) keeps it. Pending reminder alarms are rebuilt when the process starts (the update restarts it) and by the daily worker, so they move to 18 too.
- Tests: in CandleLightingCustomsTest, ISRAEL is now 18. In MinistryCandleLightingTest, Be'er Sheva's Ministry rows are checked as a fixed 20 from sea level, and a new test asserts its custom is 18, two minutes later on 25 Dec 2026. PROJECT_SPEC.md is updated, and its Tel Aviv / Bnei Brak figure is corrected from 20 to 22. No string, DESIGN.md text or docs/ or fastlane text stated 20 for the rest of Israel.
- dayinfo: `scripts/dayinfo 2026-12-25 --city "Be'er Sheva"` gives candle lighting at 16:26, with the basis "custom ISRAEL: 18 min before the sea-level sunset; that sunset 16:44:29" (16:24 at 20).
- Baselines: only candle_customs_{jerusalem,new_york}_{en_light,he_dark} changed (the rest-of-Israel row now reads 18). Recording every screenshot test changed nothing else.

- CandleLightingEngineTest.eachPlaceGetsItsCustomByDefault: Be'er Sheva now expects 18. The full gate (assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug) gives BUILD SUCCESSFUL; the log is /tmp/task-143/gate2.log.
<!-- SECTION:NOTES:END -->
