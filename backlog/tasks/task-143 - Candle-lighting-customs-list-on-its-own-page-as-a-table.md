---
id: TASK-143
title: Candle-lighting customs list on its own page, as a table
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T20:09:38Z'
updated_date: '2026-12-23T20:09:39Z'
field_updated_at:
  status: '2026-12-23T20:09:39.097Z'
  assignee: '2026-12-23T20:09:39.097Z'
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
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-23), with a phone screenshot of Settings → Candle lighting time: the dialog shows 'Follow local custom' / 'A fixed number of minutes' and below them the whole customs list (40 min at the city's height: Jerusalem, Beitar Illit, …; 40 at sea level: Petah Tikva; 30: Haifa, the Krayot, …; 22: Tel Aviv, …; 20: the rest of Israel; 18: the Diaspora) as bold headings with comma lists. The owner finds it looks horrible.

Wanted: the dialog keeps only the choice (and the fixed-minutes stepper), with a link/row such as 'See each city's custom' that opens a sub page. The sub page shows the customs as a table: minutes, counted from (city's height or sea level), and the places; readable in Hebrew (RTL) and at 200% font. The data comes from the same source the engine uses (CandleLightingCustoms), not a second copy. Consider showing which custom applies to the user's selected city. Design against specs/DESIGN.md; the same page could be reachable from the walkthrough's candle-lighting mention if one exists (check, don't add one otherwise).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The candle-lighting dialog no longer lists the customs; it has an entry to a customs page
- [ ] #2 The customs page shows a table (minutes, basis, places) built from CandleLightingCustoms, in EN and HE, light and dark, with nothing cut off at 200% font
- [ ] #3 Roborazzi baselines for the dialog and the new page, checked against DESIGN.md; the gate passes
<!-- AC:END -->
