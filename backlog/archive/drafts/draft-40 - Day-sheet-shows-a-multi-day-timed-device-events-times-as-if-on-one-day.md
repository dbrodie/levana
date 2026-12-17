---
id: DRAFT-40
title: Day sheet shows a multi-day timed device event's times as if on one day
status: Draft
assignee: []
created_date: '2026-12-17T19:41:28Z'
labels:
  - design-review
  - day-sheet
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.4.3. The day sheet's device-event row shows `start – end` clock times (`DayDetailScreen.SystemEventsSection`). For a timed event over several days (e.g. Sunday 22:00 to Tuesday 10:00) every listed day shows "Day n of 3 · 10:00 PM – 10:00 AM", although the event runs all day on the middle day and the end time belongs to another date. TASK-57.4.3 added only the "Day n of m" prefix. Proposal: on a multi-day timed event, show "From 10:00 PM" on the first day, "All day" in between and "Until 10:00 AM" on the last (the same rule TASK-57.4.9 picks for end times in the Agenda), so the day sheet and the Agenda agree.
<!-- SECTION:DESCRIPTION:END -->
