---
id: DRAFT-77
title: >-
  Card corner radii: Agenda and calendar-selection cards hardcode 16dp, outside
  the shape scale
status: Draft
assignee: []
created_date: '2026-12-23T14:50:10Z'
labels:
  - design
  - ui
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found while writing specs/DESIGN.md (TASK-136). The theme's shapes are small 12dp, medium 18dp, large 24dp (`ui/theme/Theme.kt`), and day cards use `MaterialTheme.shapes.medium`. Other cards hardcode their radius instead:
- `ui/agenda/AgendaScreen.kt` `AgendaCard`: `RoundedCornerShape(16.dp)`, between small and medium.
- `ui/calendarselection/CalendarSelectionScreen.kt:173`: `RoundedCornerShape(16.dp)`.
- `ui/zmanim/ZmanimScreen.kt:87`: `RoundedCornerShape(18.dp)`, the same as `shapes.medium` but not bound to it.
So the Agenda's cards are visibly a little less rounded than the day sheet's cards and the Zmanim groups (compare `app_agenda_en_light.png` with `app_day_sheet_shabbat_expanded_en_light.png`). Proposal: use `shapes.medium` for every card (or decide that list-entry cards are 16dp and add that to the scale and DESIGN.md), and re-record the affected baselines. DESIGN.md currently says "Cards use `shapes.medium`".

## Note for the coordinator: two archived drafts share the id DRAFT-58

Not a draft. `backlog/archive/drafts/` already held `draft-58 - Far-apart-same-named-places-with-a-population-copied-from-a-namesake.md` before this task; archiving the Figma DRAFT-58 (`Promote the TASK-125.3 Figma page…`) adds a second file with the same id. Both are archived, so nothing lists them, but `backlog draft restore DRAFT-58` would be ambiguous. Probably from two branches filing drafts in parallel.
<!-- SECTION:DESCRIPTION:END -->
