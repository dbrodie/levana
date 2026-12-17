---
id: DRAFT-40
title: 'Agenda: sort a multi-day device event''s last day by its end time'
status: Draft
assignee: []
created_date: '2026-12-17T20:07:20Z'
labels:
  - agenda
  - design-review
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.4.9. On the last day of a timed device event that spans several days, the Agenda card now reads "Until 6:00 AM". But `DeviceEventItem.time` is null on every day except the first, so `AgendaAssembler.order` puts this card among the all-day entries (before candle lighting and other timed items) rather than at 6:00. Repro: create a device event Fri 22:00 → Sat 06:00. On Saturday, "Night shift · Day 2 of 2 · Until 6:00 AM" is listed with the all-day entries. Evidence: /Users/daniel/.paseo/evidence/task-57.4.9/agenda_en_12h.png (Sat 19). Proposal: decide whether "until" items should sort by their end time among the timed items, or stay grouped with the all-day items (the current behaviour, arguably right for a continuation). This is an owner call.
<!-- SECTION:DESCRIPTION:END -->
