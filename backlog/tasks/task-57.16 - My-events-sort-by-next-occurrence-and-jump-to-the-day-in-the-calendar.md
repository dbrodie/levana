---
id: TASK-57.16
title: 'My events: sort by next occurrence and jump to the day in the calendar'
status: Done
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T08:38:55Z'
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
- [x] #1 Both tabs are sorted by next occurrence (soonest first, today included), using the shared occurrence logic; rows do not show the next occurrence
- [x] #2 From each event and birthday the user can open the Month calendar on its next occurrence with that day selected; placement chosen in Figma and consistent across both tabs
- [x] #3 Verified on an emulator in English and Hebrew, including a yahrzeit with Adar rules and an event whose date is due today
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Design: Figma page 'TASK-57.16 — My events sort and jump' (node 161:11939): building block 'My events / List card — with Show in calendar' (161:11940), six list frames (light, dark, Hebrew × Events/Birthdays), jump-result references (phone Month + sheet, Hebrew Month, foldable Month + day panel) and a reasoning note.
Placement decision: a trailing 'Show in calendar' icon button on each row (Icons.Outlined.CalendarMonth, onSurfaceVariant), inside Delete so the red Delete stays at the row edge (E2). Why a row button: the list answers 'when is it next?', so the jump is one tap from it; the editors are forms where it would be two taps away and missing while adding. One row pattern serves both tabs. If TASK-57.4 moves Delete into the editor (E2), the calendar button becomes the only trailing action. Content description 'Show <title> in the calendar' / 'הצגת <title> בלוח השנה'.

Implementation: HebrewDateMatcher.nextOccurrence = first of occurrencesBetween(from, from+2y) (no new calendar math); PersonalEventRepository.nextOccurrences (with the yahrzeit rules) and ContactBirthdayRepository.nextOccurrences. EventsViewModel (now takes DeviceContext) publishes both lists sorted by (next occurrence, title/name by Collator, key) plus the date maps; re-sorts on DeviceContext.todayUpdates and on resume (LoadEvents). The DAO's ORDER BY is untouched (other callers). Rows get onShowInCalendar; LevanaNavHost now shares showDayInMonth (the agenda's CALENDAR_SHOW_DAY path: pop to Month, GoToDate selects the day, sheet/day panel follows). Export now writes events in the displayed (next-occurrence) order.

Tests: EventsSortTest (today first, ties by title, Adar yahrzeit both/Adar II in leap 5787, 30 Cheshvan, midnight signal and resume re-sort, birthdays incl. Adar→Adar II), NextOccurrenceTest, EventsSortAndJumpTest (real MainActivity: Roborazzi baselines events_sorted_{events,birthdays}_{en_light,he_dark}; jump from both tabs on phone and Fold8 inner landscape asserts the selected Month cell). Existing VM constructors updated (EventsFileIoTest, EventsPermissionStateTest, VerifyCandidateIoTest).

Verification on commit f828dd2 (code; this notes commit follows it): ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug — BUILD SUCCESSFUL (log /Users/daniel/.paseo/evidence/task-57.16/gradle-full.log). Emulators (device date 2026-12-16 = 6 Tevet 5787): Levana_Agent_Template_API_36_1 phone and Levana_Fold8_API_36_1 inner display, events imported from evidence/events.csv, birthdays via contacts provider. Order seen in EN and HE on both: Events = Parents anniversary (today) > Aliyah, Brit Yosef (1 Shevat tie) > Grandpa Moshe (yahrzeit 14 Adar 5785, both-Adars rule → 14 Adar I) > Siyum (20 Adar I) > Aunt Rivka (30 Cheshvan 5788) > Chanukah party (25 Kislev 5788); Birthdays = Sarah (today) > Avi, David (3 Shevat tie) > Yossi (1 Adar → 1 Adar II) > Miriam. Jumps: phone EN yahrzeit → Feb 21 2027 selected, sheet peeking; phone EN birthday → Mar 10 2027 (1 Adar II); phone HE 30 Cheshvan → Nov 30 2027; Fold8 EN yahrzeit → day panel '14 Adar I 5787' with 'Grandpa Moshe (Adar I)'; Fold8 EN birthday → Jan 2027; Fold8 HE today's birthday → today with both today's items; Fold8 HE yahrzeit → Feb 2027 panel 'Grandpa Moshe (אדר א׳)'. Evidence: /Users/daniel/.paseo/evidence/task-57.16/*.png.
Limitations: midnight/time-zone re-sort verified by unit tests only, not on device; device checks in light theme only (dark covered by Figma + HE-dark Roborazzi).
Store listing: My events list is in no store screenshot (shot 7 shows the editor) and the store text makes no ordering claim — no store-listing label. Handover: backlog/handover/TASK-57.16.md (2 proposed drafts).

2026-12-16 coordinator: handover drafts filed as DRAFT-17 DRAFT-18 .

2026-12-16 coordinator: merged in 3f2baa2; local gate passed; CI on master passed (run 49754472726).
<!-- SECTION:NOTES:END -->
