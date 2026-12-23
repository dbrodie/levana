---
id: TASK-137
title: About's city-data row links only to GeoNames
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T20:36:43Z'
updated_date: '2026-12-23T15:18:04Z'
field_updated_at:
  content: '2026-12-23T15:13:11.095Z'
  status: '2026-12-23T15:18:04.443Z'
  assignee: '2026-12-23T15:18:04.443Z'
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
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-125.3. The About screen's "City data" row now credits "© OpenStreetMap contributors, ODbL" on its second line (OSM's attribution guideline), but tapping the row still opens geonames.org only. OSM's guideline prefers the credit to link to openstreetmap.org/copyright. THIRD_PARTY_NOTICES.md (linked from the Licences row) already covers ODbL.

Proposal: open a small chooser or the third-party notices from this row, or split it into two rows (GeoNames, OpenStreetMap), each with its own link.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 About shows separate GeoNames and OpenStreetMap credit rows, each opening its own page (OSM's links to openstreetmap.org/copyright)
- [ ] #2 English and Hebrew, light and dark renders checked against specs/DESIGN.md; baselines re-recorded; full gate passes
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner (2026-12-23): promote; split the row into two, "GeoNames" (geonames.org, CC BY 4.0; also the source of the bundled city heights) and "OpenStreetMap" (openstreetmap.org/copyright, ODbL), each opening its own page. Start after TASK-57.38 merges (it re-recorded the About baselines).
<!-- SECTION:NOTES:END -->
