---
id: TASK-113
title: >-
  Agenda: sort a multi-day device event's later days as if they start at
  midnight
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T20:07:20Z'
updated_date: '2026-12-18T06:22:38Z'
labels:
  - agenda
  - design-review
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.4.9. On the last day of a timed device event that spans several days, the Agenda card now reads "Until 6:00 AM". But `DeviceEventItem.time` is null on every day except the first, so `AgendaAssembler.order` puts this card among the all-day entries (before candle lighting and other timed items) rather than at 6:00. Repro: create a device event Fri 22:00 → Sat 06:00. On Saturday, "Night shift · Day 2 of 2 · Until 6:00 AM" is listed with the all-day entries. Evidence: /Users/daniel/.paseo/evidence/task-57.4.9/agenda_en_12h.png (Sat 19). Proposal: decide whether "until" items should sort by their end time among the timed items, or stay grouped with the all-day items (the current behaviour, arguably right for a continuation). This is an owner call.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 On the last day, a timed multi-day device event (e.g. Fri 22:00 → Sat 06:00) sorts after all-day items and before every other timed item
- [ ] #2 Middle days of a timed multi-day device event sort the same way (as at midnight)
- [ ] #3 First-day ordering and the card text are unchanged; unit tests cover the ordering
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision (2026-12-18): match Google/Apple Calendar. On every day after the first, a timed multi-day device event sorts as if it starts at midnight (00:00): after the all-day items, first among the timed items (candle lighting etc.). The card text is unchanged ("Until 6:00 AM" on the last day, "All day" on middle days, as TASK-57.4.9 made it).
<!-- SECTION:NOTES:END -->
