---
id: DRAFT-87
title: 'Agenda date rail: follow the month grid''s today pill'
status: Draft
assignee: []
created_date: '2026-12-23T22:24:12Z'
labels:
  - agenda
  - design
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TASK-144 replaced the month grid's filled primary circle for today with a primaryContainer pill around both day numbers (`TodayPill` in `ui/calendar/CalendarScreen.kt`; specs/DESIGN.md "Month cell"). The Agenda date rail (`DateRail` in `ui/agenda/AgendaScreen.kt`) still marks today with its own filled `primary` circle and `onPrimary` number, so the two screens now mark today differently. The coordinator is asking the owner about it separately. Proposal: decide whether the Agenda rail should use the same pill (primaryContainer, bold onPrimaryContainer number) or keep the circle, and record the rule in DESIGN.md. The Month widget (`widget/MonthWidget.kt`, a primaryContainer-tinted cell with a primary bold number) and the Hebrew date picker (a 1dp primary ring) also differ, and could be considered in the same decision. Originating task: TASK-144.
<!-- SECTION:DESCRIPTION:END -->
