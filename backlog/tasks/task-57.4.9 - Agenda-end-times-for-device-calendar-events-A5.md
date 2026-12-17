---
id: TASK-57.4.9
title: 'Agenda: end times for device-calendar events (A5)'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:23:35Z'
updated_date: '2026-12-17T19:49:35Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 123000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 A5 (owner 2026-12-17: 'Sure, let's show end times'). Device-calendar events in the Agenda show only the start ('10:00 AM'). Show start–end ('10:00–11:00 AM', localized; all-day events unchanged; events ending on a later day handled sensibly). Keep the calendar colour. Also apply wherever the same device event row appears (day sheet) if it shows only a start time.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Timed device events show start–end in the Agenda (and day sheet if applicable), EN+HE, 12/24h per device setting
- [ ] #2 All-day and multi-day device events still read correctly
- [ ] #3 Unit test for the time-range formatting; screenshots re-recorded
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Domain: SystemCalendarEvent.timesOn(date) -> EventDayTimes (AllDay | Range(start,end) | From(start) | Until(end)). All-day events and middle days of a timed multi-day event are AllDay; first day From, last day Until (an end at midnight makes the last listed day AllDay); a one-day event (incl. one ending at the next midnight) is a Range.
2. UI: formatClockTimeRange in ClockTime.kt — '10:00–11:00 AM' (shared marker collapsed), '11:00 AM – 1:00 PM', '10:00–11:00' in 24h; isolated in Hebrew like formatClockTime. formatEventDayTimes(times, ...) with All day / From %s / Until %s strings (EN+HE).
3. Use it in the Agenda device-event card (trailing) and the day sheet's calendar-events section (replacing its start – end).
4. Tests: unit tests for range formatting (12/24h, shared/different marker, midnight crossing, Hebrew isolation/marker) and timesOn (single, overnight, multi-day, midnight end, all-day). Add a timed multi-day/overnight device event to screenshot fixtures where useful; re-record baselines.
5. Gate + :app:verifyRoborazziDebug; emulator check EN/HE 12/24h; evidence in /Users/daniel/.paseo/evidence/task-57.4.9/; Figma production frames updated.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Folded in DRAFT-40 (from TASK-57.4.3): the day sheet shows a multi-day timed device event's start–end times on each day as if it were a one-day event; show the right times per day (e.g. 'from 10:00' on the first day, 'until 15:00' on the last, 'all day' in between) together with the end-time work.
<!-- SECTION:NOTES:END -->
