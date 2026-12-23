---
id: TASK-144
title: 'Today marker in the month grid: design alternatives to the filled circle'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T20:34:08Z'
updated_date: '2026-12-23T20:34:08Z'
field_updated_at:
  status: '2026-12-23T20:34:08.580Z'
  assignee: '2026-12-23T20:34:08.580Z'
labels:
  - calendar
  - design
dependencies: []
priority: medium
ordinal: 159000
workflow_history:
  - at: '2026-12-23T20:34:08Z'
    status: To Do
  - at: '2026-12-23T20:34:08Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner (2026-12-23): the filled circle behind today's day number (TASK-57.4.11, ui/calendar MonthGrid/DayCell, TODAY_MARKER_SIZE) is what makes the month grid look bad. In 0.4.7 today was a tinted box around the whole cell (compare app_calendar_en_light.png at v0.4.7 and master). Wanted: several alternative designs rendered for the owner to choose from, then the chosen one implemented.

Options to render at least (more if useful): A) back to a tinted cell for today (as 0.4.7) with the selected day as an outline; B) today's numbers (Gregorian and Hebrew) in primary colour and bold, no shape; C) a short bar or dot under today's number; D) a thin ring instead of a filled circle; E) a rounded tinted pill behind both numbers (Gregorian and Hebrew) of today's cell. Each must stay distinct from the selected-day outline, the Shabbat/Yom Tov warm tints and holiday themes, in light and dark, Gregorian and Hebrew month modes, and with both today and selection on the same day.

Process: render the options first (Roborazzi or scripts/dayinfo --render, EN light, HE dark, Hebrew month mode, a Shabbat today, today = selected) into an evidence folder, and bring them to the coordinator for the owner's choice. Implement only the chosen option, check it against specs/DESIGN.md and update DESIGN.md's rule for today if it changes. The widgets' today marker should follow if they share it (check).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 At least five alternatives rendered side by side in light and dark, presented to the owner
- [ ] #2 The owner's chosen option is implemented in the month grid (and wherever the same marker is used), with DESIGN.md updated
- [ ] #3 Baselines re-recorded and checked; the gate passes
<!-- AC:END -->
