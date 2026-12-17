---
id: TASK-57.4.3
title: Multi-day events and holidays marked as day n of m everywhere (A6)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:50Z'
updated_date: '2026-12-17T19:49:35Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 117000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 A6 (owner 2026-12-17): two identical 'Rosh Chodesh Kislev' cards on consecutive days look like a duplicate. The owner wants every multi-day occurrence marked so consecutive days are distinguishable: two-day Rosh Chodesh, multi-day Yom Tov / Chol Hamoed / Chanukah, and multi-day personal or device-calendar events. The day sheet already shows 'Day n of m' for Yom Tov (TASK-57.2).
First verify where this is missing (Agenda, day sheet, month chips, widgets, notifications), then apply one consistent pattern, e.g. 'Rosh Chodesh Kislev · day 1 of 2'. Month-grid chips may stay short if space doesn't allow.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 An inventory of where multi-day items appear and whether they show which day they are, recorded in the notes
- [x] #2 Agenda and day sheet mark day n of m for multi-day holidays (incl. two-day Rosh Chodesh) and multi-day events, EN+HE
- [x] #3 Unit tests for the day n of m computation (incl. year boundaries)
- [x] #4 Screenshots re-recorded; Figma updated to match
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Inventory (task notes): where multi-day items appear and whether they show day n of m.
2. One helper, domain/model/DaySpan.kt: DaySpan(number,count); holidaySpan(holiday, date, holidaysOn) (moved from DayCards.festivalSpan, festival keys unchanged: Pesach+Chol Hamoed, Sukkot+Chol Hamoed+Hoshana Rabba); eventSpan(dates, date) for device events. SystemCalendarEvent gets its covered dates (the repository's coveredDates).
3. Agenda: HolidayItem and DeviceEventItem carry their DaySpan (AgendaAssembler, AgendaRepository memoizes DayInfo for neighbouring days); the card's secondary line shows 'Day n of m' (sheet_day_of, EN+HE) before any location; accessibility description too. Search results reuse the same cards.
4. Day sheet: holiday cards already show it (TASK-57.2); device-event rows get 'Day n of m' before 'All day' / times.
5. Unit tests: DaySpanTest (Gregorian and Hebrew year boundaries, Israel vs Diaspora, two-day Rosh Chodesh, device-event spans), AgendaAssembler/Repository tests.
6. Re-record Roborazzi baselines, before/after evidence, Figma production frames, gate.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Inventory (before this task, commit 0b896a35)
| Surface | Multi-day items | Day n of m? |
|---|---|---|
| Agenda list | Two-day Rosh Chodesh, Yom Tov (incl. Diaspora second days), Chol Hamoed, Chanukah, Pesach/Sukkot ranges, device events over several days (listed on each date) | No: identical cards on consecutive days (the A6 report) |
| Agenda search results | Same cards as the list | No |
| Day sheet (Month and Agenda panel) holiday cards | All of the above | Yes since TASK-57.2 (DayCards.festivalSpan, sheet_day_of) |
| Day sheet device events | Events over several days | No: 'All day' or start–end times only |
| Day sheet Tonight card | Chanukah night n; other holidays by name | Chanukah only (night n); unchanged |
| Month-grid chips | Names only | No; stays short by design (TASK-57.4.10 owns the chips) |
| Today widget | Today's first holiday name | No; one day only, nothing consecutive to confuse; unchanged |
| Month widget | Category markers only | n/a |
| Holiday notifications | Only a holiday's start is announced (holidayReminders skips continuing days) | n/a |
| Personal events, yahrzeits, birthdays | Always single-day (one Hebrew date) | n/a |

## Change
- One helper, domain/model/DaySpan.kt: DaySpan.ofHoliday (moved from DayCards.festivalSpan, same festival keys; the caller's holidaysOn gives Israel or Diaspora) and DaySpan.ofDates. SystemCalendarEvent carries its covered dates (the repository's coveredDates); daySpan(date).
- Agenda: HolidayItem and DeviceEventItem carry their DaySpan; AgendaRepository memoizes DayInfo so neighbouring days are read once, including days outside the loaded range. Cards show 'Day n of m' (sheet_day_of, EN 'Day %1$d of %2$d', HE 'יום %1$d מתוך %2$d') as the secondary line, before a device event's location; also in the TalkBack description. Search results use the same cards.
- Day sheet: device-event rows prefix 'Day n of m · ' to 'All day' / the times. Holiday cards unchanged.

## Verification (tested commit 425115b8)
- Gate: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug, BUILD SUCCESSFUL; 1184 tests, 0 failures, 8 skipped; lint 0 errors (the 2 DayDetailScreen warnings are pre-existing ModifierParameter lines).
- New tests: DaySpanTest (two-day and one-day Rosh Chodesh; Chanukah 5788 across 1 Jan 2028; Rosh Hashanah at the Hebrew new year, two days in Israel too; Pesach 8/7 days Diaspora/Israel; Shavuot; Sukkot through Hoshana Rabba; device dates across the year end and midnight ends), AgendaAssemblerTest, AgendaRepositoryTest (last day of Pesach loaded alone: 8 of 8 Diaspora, 7 of 7 Israel).
- Re-recorded baselines: app_agenda_month_header (EN light, HE dark; screenshot fixture adds an all-day 'Family trip' over 30 Kislev–1 Tevet), day_panel_chanukah_rosh_chodesh_friday (EN, HE; adds the same trip on its second day), foldable_agenda_fold8 cover/inner portrait/ultra inner portrait, listdetail_agenda_fold8_ultra_inner_portrait collapsed/list 40/50/65.
- Evidence: /Users/daniel/.paseo/evidence/task-57.4.3/before/ (previous baselines) and after/.
- Figma: production Agenda frames on Screens — Light (5 frames), Dark (5), Hebrew (2) now show 'Day 1 of 2' / 'Day 2 of 2' ('יום 1 מתוך 2') under the two Rosh Chodesh Kislev cards; the Agenda / Card component description documents the rule. Day sheet frames already showed day n of m.
- Limitation: no emulator run. The change is covered by the Robolectric screenshots and unit tests only.
- Handover: backlog/handover/TASK-57.4.3.md (1 proposed draft: a multi-day timed device event's times in the day sheet).

CI run 50141494635 passed on master (0b0bc0b26cdd545fead671ab23510b27b009d924).
<!-- SECTION:NOTES:END -->
