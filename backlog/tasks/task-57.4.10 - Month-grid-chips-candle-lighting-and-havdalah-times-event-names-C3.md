---
id: TASK-57.4.10
title: 'Month grid chips: candle-lighting and havdalah times, event names (C3)'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:23:35Z'
updated_date: '2026-12-17T19:47:13Z'
labels:
  - design-review
  - store-listing
dependencies: []
parent_task_id: TASK-57.4
ordinal: 124000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 C3 (owner 2026-12-17).
- Friday (and erev Yom Tov): replace the generic 'Candles' chip with the candle-lighting time and a candle glyph, e.g. '🕯 4:33' (use a proper icon, not an emoji, if it fits the chip).
- Shabbat (and Yom Tov ending): show the Havdalah time (Shabbat out) with a havdalah-candle style glyph instead of only the parasha chip. Terminology per specs/TERMINOLOGY.md: 'Candle lighting' / 'Havdalah' (הדלקת נרות / הבדלה); the chip itself shows the glyph + time. TASK-57.12 plans Outlined.WbTwilight for candle lighting and Outlined.Bedtime for Havdalah — use or align with that icon map.
- Personal-event chip shows the event's name (e.g. 'Grandpa Moshe') instead of 'Personal event'; device events likewise their title where space allows.
- Keep the two-chip limit and sensible priority (holiday, parasha, times, events); full detail stays in the day sheet and content descriptions.
Design on a Figma task page first (specs/FIGMA.md), owner accepts, then implement. Coordinate with TASK-57.12 (chip text size floor 11sp) — the times must still fit.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Design on a Figma task page accepted by the owner
- [x] #2 Friday/erev Yom Tov chip shows candle-lighting time with glyph; Shabbat/Yom Tov-out chip shows Havdalah time with glyph (EN+HE, 12/24h)
- [x] #3 Personal and device event chips show the event name
- [x] #4 Content descriptions read the full meaning (e.g. 'Candle lighting 4:33 PM')
- [x] #5 Screenshots re-recorded; Figma production frames updated
- [x] #6 Edge case verified: Shabbat followed directly by Yom Tov (and Yom Tov → Shabbat, two-day Yom Tov second night) — Saturday shows no Havdalah but the later candle lighting for Yom Tov (after tzeit); results recorded; any app error goes in the handover as a separate fix (owner: open a task, don't start it)
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Phase 1 (design, done): Figma page "TASK-57.4.10 — Month grid chips: candle lighting, havdalah, event names" (node 191:8680): building block `Day cell / Time chip` (191:8704; Kind=Candle lighting|Havdalah × LTR|RTL), icons `icon/candle_outlined` (Material Symbols "candle") and `icon/bedtime_outlined`; October 2026 month (New York) in EN light/dark and HE light/dark; options panel (glyph pair A/B/C, priority P1/P2/P3, rules). Screenshots: /Users/daniel/.paseo/evidence/task-57.4.10/design/. Waiting for owner acceptance before code.

Phase 2 (after acceptance):
1. Data: HebrewDay gains candle-lighting/havdalah times and flags plus personal and device event titles. CalendarViewModel fills them for the visible months: times from ZmanimRepository.getShabbatInfo (active city, candle offset, Israel/Diaspora), the same source as the day sheet and reminders; titles from PersonalEventRepository / contact birthdays / SystemCalendarRepository (instead of dates and colours only).
2. Pure chip selection `dayChips(...)` in ui/calendar: accepted priority, at most two chips, personal before device events; time chip = glyph + time (12h without AM/PM, 24h HH:mm), fallback word when the time is unavailable. Unit tests: Friday, erev Yom Tov, Shabbat, Shabbat→Yom Tov (no havdalah, candle lighting at tzeit), Yom Tov→Shabbat, two-day Yom Tov, busy days, polar fallback.
3. DayCell renders the chips (Row: 11dp glyph + text; glyph dropped before the time is cut), content descriptions "Candle lighting 4:33 PM" / "Havdalah 7:13 PM" and event titles; strings EN/HE.
4. Glyph per the accepted option (candle as a vector drawable from Material Symbols if chosen).
5. Re-record affected Roborazzi baselines; emulator check (light/dark, EN/HE, 12/24h); move the accepted building blocks to Components and update the Screens month frames.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Edge case audit (AC #6), commit 0b896a35 + design commit

Probe: a throwaway unit test (deleted) ran ZmanimRepository.getShabbatInfo / hasCandles / getCandleLightingInstant / getObservanceEnd and CalendarRepository's grid flag for every day 2026-01-01..2030-12-31, New York (Diaspora) and Jerusalem (Israel).

- Shabbat directly followed by Yom Tov: no havdalah on Saturday; candle lighting at nightfall (tzeit). E.g. NY Sat 2029-05-19 (Shavuot from Saturday night) candles 20:58, havdalah none, run ends Mon 2029-05-21 21:00; Jerusalem same date candles 20:12; NY Sat 2026-09-12 (Rosh Hashanah) 19:50; Sat 2026-10-03 Shemini Atzeret→Simchat Torah 19:15; 2027-10-02, 2027-10-16, 2029-03-31 (Pesach), 2030-09-28, 2030-10-12 likewise. Correct.
- Yom Tov on Friday into Shabbat: candle lighting before sunset. NY Fri 2026-05-22 (Shavuot) 19:54; Fri 2028-09-22 (Rosh Hashanah day 2) 18:34; Jerusalem Fri 2029-04-06 (Pesach) 18:44. Correct.
- Second night of two-day Yom Tov: candle lighting at nightfall. NY Thu 2026-04-02 (Pesach) 20:03; Tue 2028-04-11 20:13; Sun 2029-05-20 (Shavuot) 20:59; Jerusalem Thu 2028-09-21 (Rosh Hashanah) 19:12. Correct.
- Grid flag: CalendarRepository's hasCandles (Friday || isErevYomTov || isErevYomTovSheni) equals ZmanimRepository.hasCandles on every date in the range, both modes (no mismatch).
- Day cards / Agenda: use getShabbatInfo key times, so the Saturday before Yom Tov shows candle lighting (tzeit), no havdalah. Existing HolyDayTransitionsTest covers RH and Sukkot on Shabbat, Shemini Atzeret on Shabbat, Pesach Thu–Fri–Shabbat.
- Notifications: ReminderAlarmPlan schedules a candle-lighting alarm per date, so the Saturday before Yom Tov gets its own alarm at the nightfall instant with "Yom Tov ends …". Correct times.
- Gaps outside the chips (not fixed here, in handover drafts): the Today widget shows the run's first candle lighting, not that evening's lighting mid-run (Saturday before Yom Tov, first day of a two-day Yom Tov); the "morning of" candle reminder fires on the morning of Shabbat / Yom Tov itself when candles are lit from an existing flame that evening. Both from code reading, not reproduced on a device.
- New chips: will use getShabbatInfo, so they follow the same rule (design shows 3 Oct 2026: Shemini Atzeret + candle lighting 7:15, no havdalah; 4 Oct: Simchat Torah + havdalah).

Store listing: store screenshots 1–3 show the month grid (StoreScreenshotTest HEBREW_MONTHS, GREGORIAN_MONTH, HEBREW_INTERFACE); the chips change visibly.

## Owner decisions (2026-12-17)

Glyph pair C: candle lighting = Material Symbols "candle" (res/drawable/ic_candle.xml, Apache-2.0, noted in THIRD_PARTY_NOTICES.md); havdalah = Icons.Outlined.LocalFireDepartment. Yahrzeit icons unchanged; the clash with TASK-57.12 is a coordinator note in the handover. Priority P1: holiday → parasha → time → personal events → device events, two chips at most. Design accepted. Chips stay 9sp and no taller (TASK-57.4.8's six-row clipping not addressed here). "Morning of" reminder: option (b), recorded in the handover draft.

## Implementation (commit 2e7042d3)

- HebrewDay gains candleLightingTime, hasHavdalah, havdalahTime, personalEventTitles, systemEventTitles. CalendarViewModel.markDays() (both month modes) fills titles from PersonalEventRepository.getEventsBetween, ContactBirthdayRepository.getBirthdaysBetween and SystemCalendarRepository.getEventsForDateRange (the Agenda's sources), and the times through HebrewDay.withEveningTimes() → ZmanimRepository.getShabbatInfo in the displayed city (same as the day sheet).
- ui/calendar/DayChips.kt: pure dayChips() selection. DayChipView.kt renders label and time chips; the glyph is as tall as the text line and drops before the time is cut; content description "Candle lighting 4:16 PM" / "הדלקת נרות 16:16", fallback words without a time.
- ClockTime.kt: formatCompactClockTime() ("4:33" / "16:33").

## Verification (tested commit 2e7042d3; code identical to the gated tree)

- Gate: `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` BUILD SUCCESSFUL (log /Users/daniel/.paseo/evidence/task-57.4.10/gate.log).
- DayChipsTest (13): P1 order, two-chip limit, personal before device, blank title fallback, missing times, compact time format; real dates New York and Jerusalem: Shabbat→Yom Tov (2029-05-19, 2026-09-12, 2026-10-03) candle lighting at nightfall after sunset, no havdalah; Yom Tov on Friday (2026-05-22, 2028-09-22) sunset−18; second nights (2026-04-02, 2028-04-11, 2028-09-21) at nightfall; havdalah only on the last day (Simchat Torah 2026-10-04 Diaspora; 2026-10-03 Israel). Existing calendar refresh tests (VerifyReactiveRefresh*, ReactiveCalendarRefreshTest, CalendarTodayRefreshTest, CalendarMonthSwipeTest) pass.
- Roborazzi: 22 month-grid baselines changed, re-recorded (AppShell, DatePicker go-to-date, Foldable, FoldableLargeText, ForcedTheme, ListDetail); others unchanged.
- Emulator (Levana_Agent_Template_API_36_1, Jerusalem, Israel mode), screenshots in /Users/daniel/.paseo/evidence/task-57.4.10/emulator/: Dec 2026 Fridays candle glyph + time, Shabbat parasha + havdalah flame, Shabbat Chanukah = Chanukah + Miketz; Sep 2026: Sat 12 Sep Rosh Hashanah + candle lighting 7:25 PM (tzeit), no havdalah; Sun 13 Sep havdalah 7:24 PM; Yom Kippur erev/out; Sukkot on Shabbat (Israel) havdalah. Personal event "Grandpa Moshe" and device event "Dentist" chips show their titles. Hebrew + dark + 24h: RTL glyph on the start side, "16:16", content descriptions "הדלקת נרות 16:16" / "הבדלה 17:18".
- Figma: task page "TASK-57.4.10 — Month grid chips…" (191:8680) marked accepted; `Day cell / Time chip` (191:8704) and `icon/candle_outlined` (191:8684) moved to Components; month-grid chips updated in place in every production frame with day cells on Screens — Light (19 frames), Dark (16) and Hebrew (9): time chips, havdalah, event names (not replaced, so concurrent edits by other tasks are kept).
- Limitations: the walkthrough mini-month illustration still shows "Candles" (handover draft); Diaspora mode not checked on the emulator (unit tests cover it); the 200% font-scale cover screen was checked in Roborazzi only.

Store listing: store screenshots 1–3 (month grid) change: Friday/Shabbat time chips and event names.

CI run 50141012324 passed on master (ccfa6ccb177ef2c46ef17ed312bb89ed3d916784).
<!-- SECTION:NOTES:END -->
