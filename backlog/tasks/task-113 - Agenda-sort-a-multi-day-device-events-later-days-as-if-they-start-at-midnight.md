---
id: TASK-113
title: >-
  Agenda: sort a multi-day device event's later days as if they start at
  midnight
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T20:07:20Z'
updated_date: '2026-12-18T06:23:45Z'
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

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. SystemCalendarEvent.sortTimeOn(date): null for an all-day event, its start time on its first day, 00:00 on every later day; plus List<SystemCalendarEvent>.inDayOrder(date): all-day first, then by sortTimeOn, then title (case-insensitive), stable.
2. AgendaAssembler.order: a DeviceEventItem of a timed event with no time (a later day) is timed at 00:00 for sorting only; DeviceEventItem.time stays null and the card text (times) is unchanged.
3. Day sheet: DayDetailViewModel sorts systemEvents with inDayOrder(date) (today it is the provider's BEGIN order, which puts a continuation before all-day events and mixes UTC-anchored all-day events with local timed ones), so its device-event order matches the Agenda's.
4. Search: AgendaSearch filters each AgendaDay's already-ordered items, so it inherits the order; no change, add a test.
5. Unit tests: last day, middle day, first day unchanged (Agenda); sortTimeOn/inDayOrder (sheet); search keeps the order.
6. Re-record changed Roborazzi baselines, delete orphans; full gate incl. verifyRoborazziDebug; emulator check of Fri 22:00 -> Sat 06:00 on Saturday.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision (2026-12-18): match Google/Apple Calendar. On every day after the first, a timed multi-day device event sorts as if it starts at midnight (00:00): after the all-day items, first among the timed items (candle lighting etc.). The card text is unchanged ("Until 6:00 AM" on the last day, "All day" on middle days, as TASK-57.4.9 made it).
<!-- SECTION:NOTES:END -->
