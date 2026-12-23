---
id: TASK-57.21.3
title: 'Zmanim widget: use the space well and mark past times clearly'
status: To Do
assignee: []
created_date: '2026-12-18T06:51:24Z'
updated_date: '2026-12-21T14:53:37Z'
labels:
  - widget
  - design-review
dependencies: []
parent_task_id: TASK-57.21
ordinal: 130000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner (2026-12-18): fold W2 and DRAFT-24 into one subtask of TASK-57.21. Not started yet.

From TASK-57.21 W2: three rows in a 3×3 cell leave about 60% empty. Reviewer suggestion: show the user's chosen zmanim (6–8 rows) or make it resizable with a density rule.

From DRAFT-24 (archived into this task):
Found in TASK-57.19. Past times now use `onSurfaceVariant` (10.9:1 dark, 8.9:1 light) instead of `onSurface` at 50% (which failed contrast). The old code comment warned that this makes past vs upcoming harder to see; on the emulator the difference is visible but subtle.
Evidence: `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/dark_home_p2.png`, `light_home_widgets_p1.png`.
Proposal: add a non-colour cue for past rows (e.g. a smaller/regular weight time, a divider before the next zman, or hide rows older than the previous zman).

Process: design first against specs/DESIGN.md, 2–3 options rendered on the JVM (`scripts/dayinfo --render widgets` and the widget screenshot tests draw only the Month widget today, so add the Zmanim widget to them first), the owner picks via AskUserQuestion, then implement. Re-record the widget screenshot baselines, run the full gate, and verify on one emulator with the widget placed on the home screen (EN + HE, light/dark). Label store-listing if the widget appears in store screenshots or the walkthrough.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The widget fills its space at common sizes with the user's chosen zmanim, per the owner's chosen density rule
- [ ] #2 Past times are clearly distinct from upcoming ones by more than colour
- [ ] #3 Checked against specs/DESIGN.md with renders; baselines re-recorded
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-127: dayinfo --render widgets renders only the Month widget. The Zmanim widget's rows are a Glance LazyColumn (a RemoteViews collection), which Robolectric leaves empty, so only the header renders (/tmp/task-127/evidence/widget-zmanim_2026-12-25_new-york_en.png). If this task needs JVM renders, compose the row content directly or expand RemoteCollectionItems by hand in the test.
<!-- SECTION:NOTES:END -->
