---
id: DRAFT-43
title: Event colour differs between month-grid chips and Agenda/day-sheet rows
status: Draft
assignee: []
created_date: '2026-12-18T05:10:23Z'
labels:
  - design-review
  - ui
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.4.6. The owner accepted option C (kind-coloured bar) on the Figma page "TASK-57.4.6 — Event rows": my events use primary, birthdays tertiary, device events their calendar's colour. The month grid's event-name chips (TASK-57.4.10, `ui/calendar/DayChips.kt`) show every personal event and birthday with the TERTIARY tone, and primary is also the colour of Torah-holiday tints and parsha chips. So a personal event is tertiary in the grid but primary in the Agenda and day sheet.

Proposal: pick one colour per kind and use it in both places (e.g. my events and birthdays tertiary in the rows too, or split the grid chips by kind). Owner decision; no code change until then.
<!-- SECTION:DESCRIPTION:END -->
