---
id: TASK-57.16
title: 'My events: sort by next occurrence and jump to the day in the calendar'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T08:12:48Z'
labels:
  - design-review
dependencies: []
references:
  - specs/reviews/2026-11-01-figma-design-review.md
parent_task_id: TASK-57
priority: low
type: feature
ordinal: 86000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decision (2026-12-16), replacing the design-review proposal (E3) to show the next occurrence in each row:

- Do NOT show the next occurrence ('in 5 days') in the rows. Rows keep today's content.
- Sort both tabs, Events and Birthdays, by next occurrence: the soonest first, from today (the device's date, per TASK-5). Today's occurrences come first. Ties sort by title/name. This replaces the current order (events by Hebrew month number starting from Nisan, birthdays in whatever order the contacts provider returns).
- Add a way to go to the event's next occurrence in the calendar: the Month screen opens on that month with the day selected and its day sheet showing (on tablets/foldables the day panel). Placement is a design decision: a button in the row, or in the event details (the event editor for Hebrew-date events, the Add/Edit birthday screen for birthdays). Choose in Figma, keep it consistent between the two tabs, and record the reasoning.

Next occurrence must use the existing occurrence logic (PersonalEventRepository / ContactBirthdayRepository, as the Agenda and TASK-10 reminders do), so yahrzeit rules, Adar I/II in leap years and dates that don't exist every year (e.g. 30 Cheshvan) are handled the same way everywhere. The sort updates when the day changes or the app resumes on a new day.

Design first in Figma per specs/FIGMA.md on a task page; Figma sample data need not be calendar-accurate. Then implement.

Finding from specs/reviews/2026-11-01-figma-design-review.md for context: E3 (Medium), Events list has no next occurrence, no sort indication, no grouping.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Both tabs are sorted by next occurrence (soonest first, today included), using the shared occurrence logic; rows do not show the next occurrence
- [ ] #2 From each event and birthday the user can open the Month calendar on its next occurrence with that day selected; placement chosen in Figma and consistent across both tabs
- [ ] #3 Verified on an emulator in English and Hebrew, including a yahrzeit with Adar rules and an event whose date is due today
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Figma task page 'TASK-57.16 — My events sort and jump' (node 161:11939): row component with a trailing neutral 'Show in calendar' icon button (CalendarMonth outlined) before Delete; Events/Birthdays lists light/dark/Hebrew; jump-result references (phone Month + sheet, foldable Month + day panel); reasoning note.
2. Shared occurrence: HebrewDateMatcher.nextOccurrence(...) = first of occurrencesBetween(from, from+2y) (no new calendar math); PersonalEventRepository.nextOccurrences(events, from) applies the yahrzeit rules; ContactBirthdayRepository.nextOccurrences(birthdays, from).
3. EventsViewModel: takes DeviceContext; keeps raw events/birthdays, publishes them sorted by (next occurrence, title/name) with a date map for the jump; re-sorts on todayUpdates and on resume (LoadEvents re-reads today and the yahrzeit rules).
4. EventsScreen: rows get the button (onShowInCalendar(date)); EventsScreen gets onShowDay; LevanaNavHost reuses the Agenda's CALENDAR_SHOW_DAY path (pop to Month, select the day, sheet / day panel shows it).
5. Tests: VM ordering (today first, Adar yahrzeit in a leap year, 30 Cheshvan, ties, day change), repository nextOccurrence, navigation test from My events to Month; Roborazzi for the changed rows (EN light, HE dark).
6. Verify on emulator phone + foldable inner profile, EN + HE; evidence under /Users/daniel/.paseo/evidence/task-57.16/.
<!-- SECTION:PLAN:END -->
