---
id: TASK-68
title: >-
  Validate the day sheet implementation against Figma and move the TASK-57.2
  frames to the production pages
status: To Do
assignee: []
created_date: '2026-12-15T22:34:19Z'
labels:
  - design-review
  - store-listing
dependencies: []
priority: medium
ordinal: 110000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-16) after TASK-57.2 merged (86c8d29). The implementing agent could not open Figma and built from the design text recorded in TASK-57.2. Compare the running app (phone sheet collapsed/expanded, tablet panel, all day kinds, EN/HE, light/dark) against the frames on the Figma page 'TASK-57.2 — Redesign the day sheet and Zmanim screen' (https://www.figma.com/design/E1IFrxKcldXbXnvXy5Nzhd/?node-id=126-73). Fix discrepancies in the app where the Figma is the approved design; record any deliberate divergence with a reason. Then, per specs/FIGMA.md, move the page's building blocks into Components and replace the old day sheet / day panel frames in Screens (Light, Dark, Hebrew) with the new ones; leave the task page as a record or remove it per FIGMA.md. Include the open design point: the Tonight card on Friday evening shows Saturday's havdalah with no day label; propose and record a decision in Figma and the task.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 App matches the approved Figma frames, or each divergence is recorded with a reason
- [ ] #2 Building blocks moved to Components; Screens (Light, Dark, Hebrew) show the new day sheet and day panel; task page handled per specs/FIGMA.md
<!-- AC:END -->
