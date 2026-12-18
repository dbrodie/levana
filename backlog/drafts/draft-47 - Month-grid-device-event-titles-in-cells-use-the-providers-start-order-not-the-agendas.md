---
id: DRAFT-47
title: >-
  Month grid: device-event titles in cells use the provider's start order, not
  the agenda's
status: Draft
assignee: []
created_date: '2026-12-18T06:33:36Z'
labels:
  - calendar
  - month-grid
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-113. `CalendarViewModel` (around line 289) fills `systemEventTitles` and `systemEventColors` for each month cell from `SystemCalendarRepository.getEventsForDateRange`, which lists events in `CalendarContract.Instances.BEGIN` (UTC epoch) order. TASK-113 made the Agenda and the day sheet list device events all-day first, then by time, with a timed event's later days at midnight (`SystemCalendarEvent.inDayOrder(date)`). The month cell can still show a different order. Example (Asia/Jerusalem): Fri 22:00 → Sat 06:00 "Night shift", Sat 00:30 "Early walk", an all-day Sat "Trip". The provider order for Saturday is Night shift, Early walk, Trip; the Agenda and sheet show Trip, Night shift, Early walk. All-day events are stored at UTC midnight, so east of UTC they can also sort after early local timed events. Not checked on a device whether the expanded month cells show enough titles for this to be visible. Proposal: apply `deviceEvents.inDayOrder(date)` in `CalendarViewModel` too (small change; may re-record month-grid baselines).
<!-- SECTION:DESCRIPTION:END -->
