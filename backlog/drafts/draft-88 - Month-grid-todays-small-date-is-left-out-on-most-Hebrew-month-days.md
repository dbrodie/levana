---
id: DRAFT-88
title: 'Month grid: today''s small date is left out on most Hebrew-month days'
status: Draft
assignee: []
created_date: '2026-12-23T22:24:12Z'
labels:
  - calendar
  - design
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
With TASK-144's pill (option 2, the owner's choice), when today's two numbers don't fit in the pill with its padding, the pill holds only the main number and today's small number is not shown. On a 393dp phone this happens on most Hebrew-month-mode days from י״א up (the bold Hebrew day is about 29-32dp of the cell's 45dp), and at large fonts (the grid caps at 1.3x). Today's full date is still in the header, the day sheet and the cell's content description. In Gregorian mode on two-digit days the two numbers fit, but only 1dp apart, as in the render the owner chose (/tmp/task-144/final/2_hug_zoom.png). Proposal: only if the owner finds either case a problem in use, revisit it (for example, regular weight for today's main number in Hebrew-month mode, which saves about 2dp). Originating task: TASK-144.
<!-- SECTION:DESCRIPTION:END -->
