---
id: TASK-57.4.6
title: One event row style across Agenda and the day sheet (A3)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:51Z'
updated_date: '2026-12-17T22:50:33Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 120000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 A3 (owner 2026-12-17): the same event is shown differently (Agenda 'Yahrzeit — Grandpa Moshe', sheet 'Grandpa Moshe / Yahrzeit'). Use one consistent row. The owner does not want the yahrzeit 'rules' type shown as part of the title: the title is the event's name; the kind/rule, if shown at all, is secondary. Design on a Figma task page first, then implement everywhere events are listed (Agenda, day sheet, search results).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Design accepted by the owner on a Figma task page
- [ ] #2 Agenda, day sheet and search show events with one row style; the title is the event name only
- [ ] #3 Screenshots re-recorded; Figma updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Owner decision 2026-12-18 on Figma page 'TASK-57.4.6 — Event rows' (node 208:74): option C, colour bar instead of icons. Events with yahrzeit rules look like any other personal event (no flame/special icon; the flame is now Havdalah's, TASK-57.4.10).
1. Shared composable EventRow (ui/components): 4dp kind-coloured bar (personal events primary, birthdays tertiary, device events the calendar colour), title = event/contact name (bodyLarge Medium), secondary bodyMedium onSurfaceVariant (occurrence label such as Adar II / delayed from 30 Cheshvan, else notes; device: location or Day n of m · location), optional trailing start/end stack.
2. Agenda + search (AgendaCard): personal, birthday and device items render the bar row inside the outlined card; drop 'Yahrzeit — ' and 'Birthday — ' titles; holidays/Shabbat/candles keep icons. TalkBack description keeps the kind.
3. Day sheet: My events and Phone calendar section rows use the same bar row; device rows keep 'Day n of m · range' in the second line (TASK-57.4.9) plus location; birthdays lose the 32dp photo/cake, yahrzeits lose the 'Yahrzeit' tag.
4. Remove unused strings; update Figma Components (Agenda / Card, Day sheet rows) and Screens; re-record Roborazzi baselines; full gate + verifyRoborazziDebug; emulator check light/dark/Hebrew.
<!-- SECTION:PLAN:END -->
