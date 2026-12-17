---
id: TASK-57.4.4
title: Same toolbar actions on Month and Agenda (N3)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:50Z'
updated_date: '2026-12-17T23:05:00Z'
labels:
  - design-review
  - store-listing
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
- [x] #1 Design on a Figma task page accepted by the owner
- [x] #2 Month and Agenda show the same toolbar actions, each labelled for accessibility
- [x] #3 Screenshots re-recorded; Figma production frames updated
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner accepted option B on 2026-12-17 (AskUserQuestion): Search · Today · Add event in the top bar on Month and Agenda; no FAB there; title dropdown = Go to date.

Implementation (commit eefb7375): CalendarTopBarActions + TodayIcon (ui/calendar/CalendarTopBarActions.kt) used by the Month and Agenda headers: Search · Today · Add event, labelled "Search"/"Today"/"Add event" (חיפוש/היום/הוספת אירוע). Today icon shows todayDayLabel(today, hebrewLeading). Month Search -> MonthSearchRoute: AgendaScreen/AgendaViewModel in searchOnly mode (no agenda window loaded; Back/close pops; a result calls showDayInMonth). Agenda Add event -> AddEditEventRoute prefilled with today's Hebrew date (the panel's day on wide windows).
Tests: TodayDayLabelTest (digits, ז׳, י״ז, ט״ו); AgendaViewModelTest "Month's search opens on the search alone"; LevanaAppNavigationTest now tells Agenda from Month by an Agenda Shabbat card (both now have Search).
Verification on the tested commit eefb7375 (same tree as the gate run): AGENTS.md gate (:app:assembleDebug :app:testDebugUnitTest :app:lintDebug) plus :app:verifyRoborazziDebug passed. 70 baselines re-recorded (Month, Agenda, foldable/list-detail, day sheet peek/expanded, go-to-date picker over Month); reviewed app_calendar_en_light, app_agenda_he_dark, foldable_font200_calendar_fold8_cover_en_light.
Emulator (Levana_Agent_Template_API_36_1, headless, English UI): Month shows Search/Today(17)/Add with labels in the UI dump; Search "Purim" -> results -> tapping Purim Katan selected 21 Feb 2027 in Month; Today returned to 17 Dec 2026; Hebrew mode shows ז׳ in the icon; Back from search returns to Month; Agenda shows the same three actions, Add event opened the editor on 7 Tevet 5787 / 17 Dec 2026. No crashes in logcat. Evidence: /Users/daniel/.paseo/evidence/task-57.4.4/emulator/. Limitation: Hebrew UI (RTL) checked through the HE Roborazzi baselines, not on the emulator.
Figma: Today icon moved to Components ("icon/today (day number)", 198:24938); Calendar month header component now has Action 1 Search, Action 2 Today, Action 3 Add (both directions); Month/Agenda title rows on Screens Light, Dark and Hebrew updated (12+12, 12+9, 1+10 instances/rows). Task page keeps options A-C with B marked accepted.
Known regression for the owner (handover draft): at 200% font on the Fold8 cover display the Month title now truncates ("November 20…").
Store listing: screenshots 1, 2 (Month) and 4 (Agenda) show the top bar, which now has Search, a dated Today icon and Add event; the coordinator refreshes them at release.

CI run 50178182974 passed on master (a2ac1868e5af2cc4cadbb0ad88ee170829309edb).
<!-- SECTION:NOTES:END -->
