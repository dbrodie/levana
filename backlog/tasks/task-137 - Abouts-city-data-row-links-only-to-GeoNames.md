---
id: TASK-137
title: About's city-data row links only to GeoNames
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T20:36:43Z'
updated_date: '2026-12-23T15:33:42Z'
field_updated_at:
  status: '2026-12-23T15:33:42.705Z'
  assignee: '2026-12-23T15:18:04.443Z'
  content: '2026-12-23T15:33:42.705Z'
labels:
  - about
  - licensing
dependencies: []
workflow_history:
  - at: '2026-12-23T15:13:10Z'
    status: To Do
  - at: '2026-12-23T15:18:04Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T15:23:31Z'
    checked: {ac: [1, 2]}
  - at: '2026-12-23T15:33:42Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-125.3. The About screen's "City data" row now credits "© OpenStreetMap contributors, ODbL" on its second line (OSM's attribution guideline), but tapping the row still opens geonames.org only. OSM's guideline prefers the credit to link to openstreetmap.org/copyright. THIRD_PARTY_NOTICES.md (linked from the Licences row) already covers ODbL.

Proposal: open a small chooser or the third-party notices from this row, or split it into two rows (GeoNames, OpenStreetMap), each with its own link.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 About shows separate GeoNames and OpenStreetMap credit rows, each opening its own page (OSM's links to openstreetmap.org/copyright)
- [x] #2 English and Hebrew, light and dark renders checked against specs/DESIGN.md; baselines re-recorded; full gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. AboutScreen.kt: replace the City data row with two rows, GeoNames (opens https://www.geonames.org/) and OpenStreetMap (opens https://www.openstreetmap.org/copyright); no leading icons (DESIGN.md, TASK-57.38).
2. Strings (values, values-iw): drop about_city_data(_summary); add about_geonames(_summary) and about_openstreetmap(_summary): what each provides (city names, coordinates and heights / municipal boundaries for candle lighting) and its licence line (geonames.org, CC BY 4.0 / © OpenStreetMap contributors, ODbL). Terms per TERMINOLOGY.md (Candle lighting / הדלקת נרות).
3. Check THIRD_PARTY_NOTICES.md matches (GeoNames: names, coordinates, heights; OSM: candle-lighting boundaries, ODbL).
4. Re-record About baselines (settings_about_en_light, settings_about_he_dark); also render EN dark, HE light and 200% font outside the worktree; compare with DESIGN.md.
5. Full gate + :app:verifyRoborazziDebug; evidence in notes; commit.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner (2026-12-23): promote; split the row into two, "GeoNames" (geonames.org, CC BY 4.0; also the source of the bundled city heights) and "OpenStreetMap" (openstreetmap.org/copyright, ODbL), each opening its own page. Start after TASK-57.38 merges (it re-recorded the About baselines).

Implemented (task branch task-137-about-credits, on top of 1422a9cd):
- About: the City data row is now two rows, no leading icons. GeoNames ('City names, coordinates and heights' / 'geonames.org, CC BY 4.0') opens https://www.geonames.org/. OpenStreetMap ('Municipal boundaries for candle lighting' / '© OpenStreetMap contributors, ODbL') opens https://www.openstreetmap.org/copyright. Hebrew: 'שמות הערים, הקואורדינטות והגבהים' and 'גבולות הרשויות להדלקת נרות' / '© תורמי OpenStreetMap, ODbL'. Candle lighting / הדלקת נרות per TERMINOLOGY.md. Strings: about_city_data(_summary) replaced by about_geonames(_summary) and about_openstreetmap(_summary), in values and values-iw.
- THIRD_PARTY_NOTICES.md checked and left unchanged: its GeoNames section already covers names, coordinates and heights (CC BY 4.0), and its OpenStreetMap section covers the candle-lighting municipal boundaries (ODbL 1.0, linking to /copyright).
- Store listing: not affected (About is in no store screenshot or text).
Verification:
- Baselines re-recorded with :app:recordRoborazziDebug --tests '*.SettingsScreenshotTest'. Only settings_about_{en_light,he_dark} and settings_about_privacy_{en_light,he_dark} changed; the privacy images changed only because the list behind the dialog changed.
- EN dark, HE light and 200% font: rendered outside the worktree into /tmp/task-137/renders/{all,font2}, using -Plevana.audit.dir (plus -Plevana.audit.fontScale=2) with variants() temporarily set to all four variants (reverted, not committed).
- Compared with DESIGN.md: plain M3 ListItems with dividers, no row icons (TASK-57.38), secondary lines onSurfaceVariant, sentence case, Hebrew fully mirrored with Latin runs (geonames.org, OpenStreetMap, ODbL) in the right order, no clipping. At 200% the rows wrap and the list scrolls; the new rows are below the fold in that capture. Nothing else on the screen changed from the previous baseline.
- Gate: assembleDebug, testDebugUnitTest, lintDebug and verifyRoborazziDebug, run with the daemon-registry flag, exit 0. 1407 tests, 0 failures. Log: /tmp/task-137/gate.log.
- Not covered: the link taps (uriHandler.openUri) were not exercised on a device. The URLs are constants.

CI run 51368533186 passed on master (ec422308e176a1ccbbbdbcde611347f543d3a7b1).
<!-- SECTION:NOTES:END -->
