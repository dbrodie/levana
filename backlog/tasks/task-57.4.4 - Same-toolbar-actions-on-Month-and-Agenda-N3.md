---
id: TASK-57.4.4
title: Same toolbar actions on Month and Agenda (N3)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:50Z'
updated_date: '2026-12-17T19:53:17Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 118000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 N3 (owner 2026-12-17): Agenda and Month should have the same top-bar buttons. Today Month has an unlabelled calendar icon and +, My events has a FAB, Agenda has search and the calendar icon but no add. Design (per specs/FIGMA.md: task page, owner acceptance first) one coherent set of actions for Month and Agenda (go to today / go to date, add event, search), make sure it makes sense with the title dropdown, then implement.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Design on a Figma task page accepted by the owner
- [ ] #2 Month and Agenda show the same toolbar actions, each labelled for accessibility
- [ ] #3 Screenshots re-recorded; Figma production frames updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Phase 1 (design, 2026-12-17): Figma page "TASK-57.4.4 — Same toolbar actions on Month and Agenda" (node 198:21666) with three options, Month + Agenda, EN and HE, light. Screenshots: /Users/daniel/.paseo/evidence/task-57.4.4/design/ (option-a-fab.png, option-b-all-in-bar.png, option-c-title-menu.png, building-block-today-icon.png).
New building block: icon/today (day number) — calendar outline with today's day in the leading calendar (17, or ז׳ in Hebrew mode).
- A: bar Search · Today; Add event as a FAB (Google Calendar). FAB covers the Shabbat column/Halachic times on Month in both directions.
- B (recommended): bar Search · Today · Add event on both screens; no FAB on Month/Agenda; My events keeps its FAB. Title dropdown stays Go to date.
- C: title dropdown menu (Today, Go to date…); bar Search · Add event. Today takes two taps.
Phase 2 (after acceptance, assuming B): shared CalendarTopBarActions composable used by both headers; TodayIcon composable; Month gets search (reuse AgendaSearch; result selects the day in Month); Agenda gets Add event (prefill the top/selected day); labels Search/Today/Add event on every action; ViewModel tests for new intents; re-record Month/Agenda/foldable baselines; emulator check EN/HE; move frames into Screens + component into Components; store-listing label (screenshots show Month and Agenda).
<!-- SECTION:PLAN:END -->
