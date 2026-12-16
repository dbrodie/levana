---
id: TASK-95
title: >-
  Figma: move the My events list card and frames from the TASK-57.16 page to
  production
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T08:31:29Z'
updated_date: '2026-12-16T19:29:12Z'
labels:
  - figma
  - design-review
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The TASK-57.16 page (node 161:11939) has a building block "My events / List card — with Show in calendar (TASK-57.16)" (161:11940) and six My events frames (light/dark/Hebrew × Events/Birthdays). Per specs/FIGMA.md, once the owner accepts the design the building block should replace "My events / List card" (20:190) in Components and the frames should replace the My events frames in Screens — Light / Dark / Hebrew (the Hebrew page has no Birthdays-list frame today). The app already implements the design.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The TASK-57.16 list card replaces 'My events / List card' (20:190) in Components, with instances updated
- [ ] #2 The six My events frames replace the old ones in Screens Light / Dark / Hebrew (Hebrew gains the Birthdays list frame); the TASK-57.16 page holds nothing that is still needed
- [ ] #3 Screenshots of the result recorded in the task notes
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16: promoted; the design is accepted (TASK-57.16 shipped). Follow specs/FIGMA.md. Figma need not be data-perfect.
<!-- SECTION:NOTES:END -->
