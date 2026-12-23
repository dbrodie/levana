---
id: TASK-145
title: 'One Shabbat card on Friday and Shabbat: candle lighting and havdalah together'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T20:34:55Z'
updated_date: '2026-12-23T21:37:13Z'
field_updated_at:
  status: '2026-12-23T21:37:13.709Z'
  assignee: '2026-12-23T20:34:56.017Z'
  labels: '2026-12-23T21:25:34.784Z'
  content: '2026-12-23T21:37:13.709Z'
labels:
  - daysheet
  - shabbat
  - design
  - store-listing
dependencies: []
priority: medium
ordinal: 160000
workflow_history:
  - at: '2026-12-23T20:34:55Z'
    status: To Do
  - at: '2026-12-23T20:34:56Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T21:25:34Z'
    checked: {ac: [1, 2, 3]}
  - at: '2026-12-23T21:37:13Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner (2026-12-23): the day sheet splits Shabbat across two cards. Friday's card (ui/daydetail/DayCards.kt, DayCardModel.Shabbat isErev=true) shows the coming Shabbat's parasha and candle lighting; Saturday's (isErev=false) shows the parasha and havdalah (and the Rabbeinu Tam line). Example, Jerusalem 2027-01-08/09 (scripts/dayinfo): Friday 'Shabbat (coming) · Parashat Vaera | Candle lighting 16:16'; Saturday 'Shabbat · Parashat Vaera | Havdalah 17:32 | Havdalah (Rabbeinu Tam) 18:10'. The owner: it makes no sense to split it; someone opening either day wants both.

Wanted: one Shabbat card, the same on Friday and on Shabbat, with everything about that Shabbat: parasha and special Shabbat (Mevarchim with the molad, Shabbat Chanukah etc. as today), candle lighting (with its basis line) and havdalah (with the Rabbeinu Tam line where the method has it), each labelled with its day (e.g. 'Friday' / 'Saturday night' or tonight/tomorrow relative to the day shown), in the card's existing style.

Consider and decide with the owner (render first): the same treatment for Yom Tov and for Shabbat/Yom Tov runs (Yom Tov into Shabbat, two-day Yom Tov: candle lighting each evening, the final havdalah), which today follow the same erev/day split; and what the Agenda, the Tonight card and the month-grid chips show (they may stay as they are). Keep the single calculation source (TASK-138 CalendarContext, keyTimes) — no second computation.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 On Friday and on Shabbat the day sheet shows the same Shabbat card with the parasha/special Shabbat, candle lighting with its basis and havdalah (and Rabbeinu Tam where shown), each time labelled with its day
- [x] #2 Yom Tov and Shabbat/Yom Tov runs handled as the owner decides after seeing renders
- [x] #3 Renders (EN light, HE dark, 200% font) for an ordinary Shabbat, Shabbat Mevarchim, a Yom Tov run, checked against specs/DESIGN.md; tests updated; the gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Phase 1 (design, renders, owner decision) then Phase 2 (implement).

Proposal (prototyped, uncommitted; renders /tmp/task-145/renders/, see README.md there):
1. Run key times from the single source: new runKeyTimes(date, shabbatInfoOn) in ui/daydetail/DayCards.kt walks back from the day to the eve (the weekday before the first Shabbat/Yom Tov day, ShabbatInfo.isShabbat/isYomTov) and forward to the last holy day, taking each day's existing keyTimes(ShabbatInfo) (ZmanimRepository.getShabbatInfo under the display CalendarContext): every evening's candle lighting with its basis, then the last day's havdalah and Rabbeinu Tam line. Each time carries KeyTime.weekday, shown as "Candle lighting, Friday" / "Havdalah, Saturday" (existing sheet_weekday_time string; Hebrew "הדלקת נרות, יום שישי"). No new computation; the view model already has shabbatInfoOn and passes it to buildDayCards.
2. Shabbat card on Friday and Shabbat is the same: parasha, special Shabbat, Mevarchim highlight with the molad (Friday now reads the molad from Shabbat), candle lighting Friday, havdalah Saturday (+ Rabbeinu Tam).
3. Yom Tov and runs, same idea: the run's times (each evening's candles, final havdalah) go on the first holy card of every day of the run and its eve: the Shabbat card when the day is Friday/Shabbat, else the Erev/Yom Tov card. Other cards unchanged.
4. Tonight card, Agenda, month chips, widgets, notifications unchanged.
5. Tests: DayCardsTest (Friday == Shabbat card times, runs: Pesach 2027 Wed-Sat, Pesach 7-8, RH 2027 Sat-Sun, Shavuot 2027, Israel one-day Yom Tov), screenshot baselines re-recorded (DayPanel), dayinfo report. DESIGN.md: DayCard entry notes the run's times. Gate incl. :app:verifyRoborazziDebug.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decisions (2026-12-23, via coordinator, after the phase-1 renders in /tmp/task-145/renders/):
a) Labels: an ordinary Shabbat (run without Yom Tov) has no day label: "Candle lighting", "Havdalah", "Havdalah (Rabbeinu Tam)" (Hebrew likewise). Only a run that includes Yom Tov labels each time with its weekday.
b) Runs: one card with the whole run's times (each evening's candle lighting, the final havdalah), including evenings already past, the same on the eve and every day of the run.
c) On a Friday that is Yom Tov, the run's times on the Shabbat card is fine.
d) The taller collapsed sheet (first card whole, capped by the existing peek fraction) is fine.

Implementation: runKeyTimes(date, shabbatInfoOn) in ui/daydetail/DayCards.kt walks the eve and the run's holy days through each day's existing keyTimes(ShabbatInfo). ShabbatInfo comes from ZmanimRepository.getShabbatInfo under the display CalendarContext, so there is no second computation. Weekday labels apply only when the run has a Yom Tov day (ShabbatInfo.isYomTov). buildDayCards takes shabbatInfoOn. Friday's Shabbat card reads the molad from Shabbat, so it is the same card as Shabbat's (isErev aside). The Tonight card, Agenda, month chips, widgets and notifications are unchanged. The walkthrough's first-page illustration draws the Shabbat card with runKeyTimes too (store-listing).

Verification (tested on the TASK-145 commit, parent 265f9170):
- Gate: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug, all with the daemon registry flag. BUILD SUCCESSFUL; 1503 tests, 0 failures, 9 skipped.
- New tests in DayCardsTest: the same card on Friday and Shabbat, unlabelled, equal to the per-day keyTimes; the Pesach 5787 Wed–Sat run, the same on all 4 days, weekdays and bases checked against the per-day times; Pesach 7–8 and Rosh Hashana 5788 Sat–Sun weekday labels; runKeyTimes empty outside a run. Updated DayInfoReportTest, DayDetailTodayTest and the existing DayCardsTest expectations.
- Baselines re-recorded (36 PNGs): app_day_sheet_shabbat_*, day_panel_{friday,shabbat_mevarchim,chanukah_rosh_chodesh_friday,evening,rosh_chodesh_omer,yom_tov}_*, listdetail_{month,agenda}_fold8_* (Shabbat day panel), walkthrough_welcome_hebrew_calendar_*. Checked against specs/DESIGN.md in EN light and HE dark: theme roles, KeyTimeRow type, Hebrew mirrored and Hebrew-only, nothing clipped. Old baselines are kept in /tmp/task-145/baselines-before/.
- Renders: /tmp/task-145/renders/README.md lists the cases. final-en-light, final-he-dark and final-en-200 (393x1700) are the final design; before-* is master; after-* is the phase-1 proposal with weekday labels everywhere. 200% walkthrough on the Fold8 cover: audit-fold8cover-200 (after) vs audit-fold8cover-200-before. At 200% rows grow and nothing truncates. Text report: /tmp/task-145/final-report.txt.
- Limitations: no emulator run. Robolectric renders cover the change; there are no widget, notification or lifecycle changes.
- Handover: backlog/handover/TASK-145.md, with 2 drafts (walkthrough Pesach illustration; walkthrough first page at 200% on the Fold8 cover) and the store-listing note.
Store listing: the walkthrough's first-page illustration and any day-sheet store screenshot of a Friday or Shabbat now show the whole Shabbat card (candle lighting, havdalah, Rabbeinu Tam).

CI run 51442304919 passed on master (d563b9dbad324ae6f8425a2ca155484bb149ff75).
<!-- SECTION:NOTES:END -->
