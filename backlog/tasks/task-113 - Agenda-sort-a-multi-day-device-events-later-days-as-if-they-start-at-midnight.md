---
id: TASK-113
title: >-
  Agenda: sort a multi-day device event's later days as if they start at
  midnight
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T20:07:20Z'
updated_date: '2026-12-18T06:41:32Z'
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
- [x] #1 On the last day, a timed multi-day device event (e.g. Fri 22:00 → Sat 06:00) sorts after all-day items and before every other timed item
- [x] #2 Middle days of a timed multi-day device event sort the same way (as at midnight)
- [x] #3 First-day ordering and the card text are unchanged; unit tests cover the ordering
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

Implementation (commit 7e8e1e4f): SystemCalendarEvent.sortTimeOn(date) (null all day, start on the first day, 00:00 later) and List<SystemCalendarEvent>.inDayOrder(date). AgendaAssembler.order sorts a timed DeviceEventItem without a time (a later day) at 00:00; DeviceEventItem.time stays null and the card text is unchanged. Day sheet: DayDetailViewModel now sorts device events with inDayOrder (it was the provider's BEGIN order in UTC, which put a continuation before all-day events). Search filters the assembled, ordered day, so it inherits the order (tested).

Tests: AgendaAssemblerTest — last day (after all-day Trip, before 00:30 and 05:00 events; time null, Until 6:00), middle day (after an all-day device event, before 08:30 and candle lighting; text All day), first day unchanged (From 22:00, after candles and 19:00), search keeps the order. New SystemCalendarEventOrderTest for sortTimeOn/inDayOrder (sheet order). With the old rule (sort by DeviceEventItem.time) temporarily restored, the last-day and middle-day tests fail (2 of 12); restored and re-run green.

Verification on 7e8e1e4f: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug — BUILD SUCCESSFUL. No Roborazzi baseline changed (no screenshot fixture has a multi-day timed device event), so none re-recorded and no orphans.
Emulator (headless Levana_Agent_Template_API_36_1, Asia/Jerusalem, stopped afterwards): local calendar with Night shift Fri 18 Dec 22:00 → Sat 06:00, Early walk Sat 00:30, Kiddush Sat 10:00, Trip all-day Sat. Agenda Sat 19: Parashat Vayigash/Havdalah, Trip (All day), Night shift (Day 2 of 2, Until 6:00 AM), Early walk, Kiddush. Fri 18: Candle lighting 4:20, Night shift From 10:00 PM (unchanged). Day sheet Sat 19, Phone calendar: Trip, Night shift, Early walk, Kiddush (before the change: Night shift, Early walk, Trip, Kiddush). No crash in logcat. Search on device not driven (single-letter queries match a year of holidays); covered by the unit test.
Evidence: /Users/daniel/.paseo/evidence/task-113/ (agenda_sat19.png, agenda_window.xml, daysheet_sat19.png, daysheet_window.xml, 01_launch.png).
Handover: backlog/handover/TASK-113.md (one draft: month-grid cell titles still in provider order).

CI run 50241233017 passed on master (9d15419f3f040bbe6585da25d31af558f0bcb761).
<!-- SECTION:NOTES:END -->
