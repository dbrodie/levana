---
id: TASK-57.4.6
title: One event row style across Agenda and the day sheet (A3)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:51Z'
updated_date: '2026-12-18T05:19:34Z'
labels:
  - design-review
  - store-listing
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
- [x] #2 Agenda, day sheet and search show events with one row style; the title is the event name only
- [x] #3 Screenshots re-recorded; Figma updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Owner decision 2026-12-18 on Figma page 'TASK-57.4.6 — Event rows' (node 208:74): option C, colour bar instead of icons. Events with yahrzeit rules look like any other personal event (no flame/special icon; the flame is now Havdalah's, TASK-57.4.10).
1. Shared composable EventRow (ui/components): 4dp kind-coloured bar (personal events primary, birthdays tertiary, device events the calendar colour), title = event/contact name (bodyLarge Medium), secondary bodyMedium onSurfaceVariant (occurrence label such as Adar II / delayed from 30 Cheshvan, else notes; device: location or Day n of m · location), optional trailing start/end stack.
2. Agenda + search (AgendaCard): personal, birthday and device items render the bar row inside the outlined card; drop 'Yahrzeit — ' and 'Birthday — ' titles; holidays/Shabbat/candles keep icons. TalkBack description keeps the kind.
3. Day sheet: My events and Phone calendar section rows use the same bar row; device rows keep 'Day n of m · range' in the second line (TASK-57.4.9) plus location; birthdays lose the 32dp photo/cake, yahrzeits lose the 'Yahrzeit' tag.
4. Remove unused strings; update Figma Components (Agenda / Card, Day sheet rows) and Screens; re-record Roborazzi baselines; full gate + verifyRoborazziDebug; emulator check light/dark/Hebrew.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Design: Figma page 'TASK-57.4.6 — Event rows' (208:73) with current rows and options A/B/C. Owner 2026-12-18: option C (kind-coloured bar instead of icons); events with yahrzeit rules get no special icon/colour (the flame is Havdalah's since TASK-57.4.10). C marked accepted on the page. Figma production updated: Components 'Agenda / Card' gained Show bar / Show icon booleans (events: bar on, icon off), 'Day sheet / Event row' (icon and Yahrzeit tag removed, bar, Secondary) and 'Day sheet / Calendar event row' (dot -> bar, Secondary); all instances on Screens Light/Dark/Hebrew switched, 'Yahrzeit — ' title prefixes removed, '(Adar II)' moved to the secondary line.

Implementation (commit 5a9a60c4): ui/EventRow.kt (EventBar, EventRow, EventRowTitle/Secondary, eventSecondary). Agenda + search cards for personal events, birthdays and device events draw the bar (primary / tertiary / calendar colour); title = name only; secondary = occurrence label and notes joined by ' · ' (device: Day n of m · location, start/end stacked trailing as before). Day sheet My events and Phone calendar rows use EventRow (device: Day n of m · times · location). Birthday rows in the sheet no longer show the 32dp contact photo/cake. TalkBack keeps the kind ('Personal event, Grandpa Moshe, Light a candle'; 'Birthday, …'). Removed strings agenda_yahrzeit_title, agenda_birthday_title, sheet_yahrzeit (en, iw).

Verification on 5a9a60c4: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug (+ checkScreenshotBaselines) BUILD SUCCESSFUL. Re-recorded 16 baselines (app_agenda_* x10, day_panel_chanukah_rosh_chodesh_friday x2, walkthrough_agenda(_update) x4); no orphans. Emulator (one headless Levana_Agent_Template_API_36_1, stopped after): seeded yahrzeits (Grandpa Moshe 12 Tevet with notes; Grandma Rivka 15 Adar 5775), a plain event and a local 'Work' calendar event; checked day sheet (yahrzeit, device row with range · location), Agenda, search 'Rivka' (Adar I / Adar II as secondary), Agenda in Hebrew + dark. No crashes. Evidence: /Users/daniel/.paseo/evidence/task-57.4.6/. Limitation: host load ~40 caused system ANR dialogs on the emulator (dismissed); birthday rows only checked in Robolectric baselines (no contacts on the emulator).

Store listing: shot 4 (Agenda entry cards: event bar, names without 'Yahrzeit —'/'Birthday —') and shot 5 (day sheet calendar-event rows) change; walkthrough 'agenda' illustration changes. Not regenerated (fastlane needs owner approval).

Handover: backlog/handover/TASK-57.4.6.md (one draft: grid chip vs row colour for personal events).

CI run 50230582020 passed on master (0b7df772174e7550bf36fed81f2fb49b0b8c90ef).
<!-- SECTION:NOTES:END -->
