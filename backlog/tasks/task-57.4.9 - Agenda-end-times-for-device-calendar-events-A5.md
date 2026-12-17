---
id: TASK-57.4.9
title: 'Agenda: end times for device-calendar events (A5)'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:23:35Z'
updated_date: '2026-12-17T20:17:53Z'
labels:
  - design-review
  - store-listing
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
- [x] #1 Timed device events show start–end in the Agenda (and day sheet if applicable), EN+HE, 12/24h per device setting
- [x] #2 All-day and multi-day device events still read correctly
- [x] #3 Unit test for the time-range formatting; screenshots re-recorded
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

Implemented (commit bc3098af): SystemCalendarEvent.timesOn(date) -> EventDayTimes (AllDay/Range/From/Until); formatClockTimeRange + formatEventDayTimes in ui/ClockTime.kt ('10:00–11:00 AM', '11:00 AM – 1:00 PM', '10:00–11:00'; whole range FSI-isolated in Hebrew); strings event_time_from/until (EN 'From %s'/'Until %s', HE 'מ־%s'/'עד %s'). Day sheet shows the range inline ('Day 1 of 2 · From 10:00 PM'). Agenda deviation from the inline example: the card stacks the start (titleMedium) over the end (bodyMedium onSurfaceVariant) in the trailing column. An inline '11:30 AM – 1:30 PM' squeezed titles to 'Kiddush…' (seen in the first baseline recording). TalkBack still reads the full range. From/Until/All day stay on one line.
Verification on tested commit bc3098af: gate (assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug) passed. New EventTimesTest covers 12/24h, shared/different marker, midnight end, zero-length, Hebrew isolation/marker, and timesOn for one-day, overnight, three-day, midnight-end and all-day events. AgendaAssemblerTest checks per-day times. Re-recorded baselines: app_agenda(_gregorian) en/he, day_panel_chanukah_rosh_chodesh_friday en/he (fixture adds Dentist 9:00–10:30 and an overnight Night shift), walkthrough_agenda(_update) en/he.
Emulator (Levana_Agent_Template_API_36_1, headless, seeded local calendar). EN 12h Agenda: Team meeting 10:00 AM/11:00 AM stacked; Night shift Day 1 of 2 'From 10:00 PM', Day 2 'Until 6:00 AM'; Conference Day 1 'From 10:00 AM', Day 2 'All day', Day 3 'Until 3:00 PM'; Lunch 11:30 AM/1:00 PM. HE 24h Agenda and day sheet are correct and RTL; the content description reads '⁨10:00–11:00⁩'. EN 12h day sheet Dec 18–22: '10:00–11:00 AM', 'Day 1 of 2 · From 10:00 PM', 'Day 2 of 2 · Until 6:00 AM', '11:30 AM – 1:00 PM', 'Day 2 of 3 · All day', 'Day 3 of 3 · Until 3:00 PM'. Evidence: /Users/daniel/.paseo/evidence/task-57.4.9/ (agenda_en_12h, agenda_he_24h, daysheet_he_24h, daysheet_en_12h_dec18..22). Emulator stopped.
Figma (production): Agenda / Card component set gains 'Trailing end' text plus a 'Show trailing end' boolean (end time stacked under Trailing, in a 'Trailing times' wrapper; existing overrides kept), with a description update. Team meeting cards on Screens Light/Dark show 10:00 AM over 11:00 AM. The Light day sheet 'Friday, erev Shabbat' row now reads '3:00–4:00 PM'. Its two calendar rows had a pre-existing override that filled the whole row with the calendar colour; the colour is moved back to the dot. The Calendar event row description documents from/until. The Hebrew page has no device-event card or row.
Store listing: the walkthrough Agenda illustration (dinner 7:00 PM over 9:00 PM) and the Agenda screen change; StoreScreenshotTest baselines are unchanged.
Handover: backlog/handover/TASK-57.4.9.md (1 draft: ordering of 'Until' items).

CI run 50147040546 passed on master (5ba05e74c2647bd4b6a3e2d072d95d41983d86d8).
<!-- SECTION:NOTES:END -->
