---
id: TASK-57.13
title: 'Date picker: reach any year quickly, the standard Android way'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T10:51:50Z'
labels:
  - design-review
dependencies: []
references:
  - specs/reviews/2026-11-01-figma-design-review.md
parent_task_id: TASK-57
priority: low
type: feature
ordinal: 83000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner direction (2026-12-16): follow the standard Android / Material 3 date picker rather than inventing something. Its year selection scrolls across a wide range (roughly 1900–2100) and it lets you type a date or year directly (M3's input mode, toggled with the pencil / keyboard icon). Aim for the minimal change to today's shared dual-calendar picker (TASK-45, refined in TASK-57.14/57.28): picking a far-away year is an edge case, so the everyday flow (picking a date near today) must stay exactly as it is and not get more cluttered.

Data: SupportedHebrewYears already allows 5600–6000 (about 1839–2240), the single source for event and birthday years. The year list should span the supported range (or a standard subset such as 1900–2100 and the matching Hebrew years, whichever is simpler and consistent), in both calendar modes (Hebrew-led and Gregorian-led), English and Hebrew.

Wanted:
- A scrollable year list that opens near the selected year and covers the whole range, like M3's year selection.
- A way to type the year (or the date) directly, accepting a Hebrew year (e.g. 5745 / תשמ״ה if practical) in Hebrew-led mode and a Gregorian year (1985) in Gregorian-led mode, with validation against the supported range. Reuse M3's input-mode pattern where it fits.
- Nothing else changes in the picker.

Process: first check what the picker does today (the year grid in the review showed only 5780–5794; it may already scroll further after TASK-45). Design in Figma on its own task page, 'TASK-57.13 — Date picker year range', from existing components, light/dark/Hebrew, showing the unchanged main flow, the year list and the typed-input state. Then stop for the owner's review before implementing.

Finding for context (specs/reviews/2026-11-01-figma-design-review.md): D2 (Medium), year grid shows 5780–5794 only, no indication of scroll range, no typed input; birth years in the 5690s–5750s are the common case for birthdays and yahrzeits.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Design on a Figma task page, approved by the owner, showing the unchanged main flow, a year list across the supported range and typed year/date input, in light, dark and Hebrew
- [ ] #2 Implemented: any supported year is reachable quickly by scrolling or typing, in Hebrew-led and Gregorian-led modes; picking a date near today works exactly as before
- [ ] #3 Verified on an emulator in English and Hebrew; affected screenshot baselines updated
<!-- AC:END -->
