---
id: TASK-57.5
title: Explore a better Agenda screen design
status: Done
assignee: []
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T13:05:58Z'
labels:
  - design-review
dependencies: []
references:
  - specs/reviews/2026-11-01-figma-design-review.md
parent_task_id: TASK-57
priority: low
type: spike
ordinal: 75000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Explore an Agenda layout that avoids the top bar repeating the first month header, and generally improves the screen.

Findings (from specs/reviews/2026-11-01-figma-design-review.md):
- **N6** (Medium) — Agenda (27:1431). Top bar "November 2026 ▾ / Cheshvan–Kislev 5787" duplicates the first list section header "November 2026 Cheshvan–Kislev 5787" directly below. *Why:* Redundant 90 dp. *Reviewer suggestion:* Pin the section header as the scrolling title (collapsing top bar) and drop the subtitle row.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Design options in Figma and a recommendation recorded
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
2026-12-16 coordinator, closed as resolved (owner): the N6 duplication is already gone. Today's Agenda (baselines app_agenda_*) starts the list directly under the top bar, and month section headers appear only when the month changes, so the top bar no longer repeats the first header. The remaining Agenda icon issue (Rosh Chodesh and Chanukah share the party icon) is covered by TASK-57.12's icon map. No Figma options were drawn, since nothing was left to explore.
<!-- SECTION:NOTES:END -->
