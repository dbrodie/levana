---
id: TASK-57.4.11
title: 'Month grid: clearer Today, and a Yom Tov tint (C6, C7)'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:23:36Z'
updated_date: '2026-12-17T23:02:01Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 125000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 C6/C7 (owner 2026-12-17: separate task, possibly with parts of TASK-57.12 on colours/themes).
- C6: Today is only a 1dp primary outline; a selected Shabbat and an unselected today differ by a stroke. Make Today the strongest signal (e.g. filled primary circle behind the day number, M3 convention), Selected = container fill, Shabbat = warm tint.
- C7: Yom Tov has no tint of its own; give it a tint distinct from Shabbat that works across the holiday themes and Material You (TASK-57.19 colour roles). Times in the grid are handled by the C3 task, not here.
Design on a Figma task page first, owner accepts, then implement. Do after the C3 chips task (same file, CalendarScreen month cell). Check overlap with TASK-57.12 and say what belongs where.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Design accepted by the owner on a Figma task page
- [ ] #2 Today is distinguishable from Selected, Shabbat and Yom Tov in every combination, light/dark, holiday themes, EN+HE
- [ ] #3 Yom Tov days have their own tint distinct from Shabbat
- [ ] #4 Screenshots re-recorded; Figma updated
<!-- AC:END -->
