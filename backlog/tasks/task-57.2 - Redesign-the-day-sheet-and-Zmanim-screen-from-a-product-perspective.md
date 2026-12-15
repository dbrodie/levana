---
id: TASK-57.2
title: Redesign the day sheet and Zmanim screen from a product perspective
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-15T22:14:48Z'
labels:
  - design-review
  - store-listing
dependencies: []
references:
  - specs/reviews/2026-11-01-figma-design-review.md
parent_task_id: TASK-57
priority: high
type: feature
ordinal: 72000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Rethink the day sheet (collapsed/expanded) and the Zmanim screen as a product: date/place context, day navigation, duplicated times, the meaning of the featured tile, and the day-specific sections (Shabbat Mevarchim/molad, Omer, Chanukah, fasts). Design in Figma first, then implement.

Findings (from specs/reviews/2026-11-01-figma-design-review.md):
- **N1** (Critical) — Calendar / Day sheet — expanded (21:660, 37:211, 44:657). The expanded sheet hides the month grid and **shows no date at all**. The top bar still says "October 2026"; the sheet shows only a "Shabbat" chip. Which day's times are these? *Why:* The day sheet is the app's primary content surface. A screenshot, a glance after returning to the app, or TalkBack gives no date. *Reviewer suggestion:* Add a sheet header: "Shabbat, 31 October · כ׳ חשון תשפ״ז" (weekday, Gregorian, Hebrew), plus the active city and "Jerusalem time" when it differs (spec). Add ‹ › day stepping or horizontal swipe in the sheet.
- **N2** (High) — Zmanim — Day list (13:236, 37:470, 44:1931). Screen title is only "Zmanim": no date, no city, no way to move to another day. *Why:* Experts open a zmanim screen to compare days (erev Shabbat, Yom Kippur). Here it's a dead end for one unlabelled day. *Reviewer suggestion:* Title "Zmanim" with subtitle "Sat 31 Oct · 20 Cheshvan · Jerusalem"; add prev/next day arrows and a date-picker action; consider a "Share / copy today's zmanim" action.
- **Z5** (Medium) — Day sheet. Quick tiles (NETZ/SHKIA/TZEIT), the Zmanim card (Sunrise/Sunset/Nightfall) and the Havdalah card all show the **same three or four numbers**; 5:27 PM appears three times. *Why:* Redundancy costs a full screen of scrolling on the most used surface. *Reviewer suggestion:* Make tiles the *user-chosen* three (they already are per the Settings row "3 shown in day panel") and drop the duplicate list; or drop the tiles and keep the list. Havdalah/Candle lighting belong in a single "Shabbat" card with Parsha.
- **Z6** (Medium) — Day sheet quick tiles. The featured (dark) tile is TZEIT — unclear whether "featured" means *next upcoming* (at 9:47 the next would be Shkia) or *most important today*. *Why:* Ambiguous emphasis. *Reviewer suggestion:* Define as "next zman" and relabel ("Next · Shkia 4:50 PM"), or remove emphasis.
- **Z8** (Medium) — Day sheet. Shabbat day shows no "Shabbat Mevarchim / molad" info, no "Shabbat ends" vs "Tzeit" distinction, no Omer/Chanukah count surface designed anywhere. *Why:* Spec commits to Omer count and molad; nothing in the file shows them. *Reviewer suggestion:* Add frames for Shabbat Mevarchim (molad line), Omer day (count card + nusach), Chanukah (candle count), fast day (start/end).
- **Z10** (Low) — Zmanim screen. Evening group cut off in every frame; Chatzot HaLaylah presence unverifiable. *Why:* Coverage. *Reviewer suggestion:* Add a full-scroll frame like Settings has.
## Product decisions (owner, 2026-11-14)

Scope: the day sheet (phone bottom sheet) and the tablet day panel, which share `DayDetailContent`. The separate Zmanim screen keeps its full list; its date/city header and day stepping (N2) are a follow-up once the sheet design settles.

Goals of the sheet, in priority order: (1) state which day and which place; (2) show the limited set of zmanim the user selected; (3) make anything interesting about the day obvious (Shabbat, Yom Tov, Rosh Chodesh, Omer, Chanukah, fasts), each with its details; (4) show the day's events, Levana's and the phone calendar's, clearly told apart; (5) never show the same number twice; (6) an ordinary weekday may be short, header and times only; no filler.

1. **Header.** Every state starts with weekday, civil date and Hebrew date (the calendar-mode setting decides which leads), the city, and the "Jerusalem time" label when the city's clock differs from the device's. Day stepping with ‹ › arrows in the header; no horizontal swipe in the sheet.
2. **No chip row** (owner, Figma comments 2026-11-15). The day cards name the state themselves (card title Shabbat / Pesach / Rosh Chodesh Tevet / Chanukah, specifics in the subtitle); a chip would repeat the card title directly above it. `DaySheetBadges` goes away.
3. **Times card.** The three quick tiles are removed. One card lists the user's selected zmanim as rows in time order, uncapped (the Settings selection stays as it is; the row text becomes "Shown in the day panel"). Rows carry the primary name, the Hebrew secondary line in the English UI, and the time; a secondary line is reserved for TASK-20 (next-day marker) and TASK-57.7 (method). On today the next upcoming row is marked "Next" (same rule as the widgets, `nextSelectedZman`) and past rows are dimmed; other days show the plain list. "More times" at the bottom opens the Zmanim screen.
4. **Candle lighting and Havdalah** are not zmanim rows and are removed from the selectable set in Settings. They live in the Shabbat / Yom Tov card, which is ordered first, above the times card, on the days it applies, so the collapsed peek shows it.
5. **Day cards**, each with a fixed set of details: Shabbat (parsha with Hebrew, special Shabbat, Candle lighting on Friday, Havdalah on Saturday, Shabbat Mevarchim with molad); Yom Tov / Chol Hamoed (name, day n of m, candle lighting, havdalah); Rosh Chodesh (month, day 1 or 2 of 2); Omer (count, week and day); Chanukah (which night; candle count later); fast day (name; start and end times later). Fast times and Chanukah candle counts are designed now with placeholders and implemented in follow-up tasks, since neither is computed yet.
6. **Events.** Two separate cards, "My events" (Levana: birthdays, yahrzeits, custom events) and "Phone calendar" (device calendars, with the calendar colour), after the day cards. Only the day's own events; no upcoming events on empty days.
7. **Evening state (today only, after sunset).** The sheet keeps the civil day. A single "Tonight" card (tonal) after the times card names the incoming day (Shabbat begins, Omer day n, Chanukah night n) with its Hebrew date, parasha and the next key times; no extra header line (owner, Figma comments 2026-11-15). Past rows dim and the Next marker moves to what remains.
8. **Collapsed peek** (owner, 2026-11-15): the header is shown only when the sheet is expanded, since the month grid already shows the selected day and the arrows are pointless beside a tappable grid; its height animates in with the sheet offset. The tablet panel always shows it. The peek is the first card (Shabbat card with its key time, or the top rows of the times card on a plain day), about 185dp, so the grid keeps its room. Nothing is rendered twice for the peek.
9. **Ordinary days** show header and times card, plus events if any. Nothing else.
10. **Interaction.** Tapping a zman row opens its explanation (TASK-57.7 method, TASK-57.31 unavailable times) once those exist; tapping an event opens it. Designed as tappable rows now.

Order of work: Figma frames (light, dark, Hebrew; ordinary day, Friday, Shabbat Mevarchim, Yom Tov, Rosh Chodesh + Omer, evening state, collapsed peek, tablet panel), then implementation in a worktree. Store listing: the day sheet appears in store screenshots; the coordinator refreshes them at release.
## Figma (done 2026-11-14, moved to its own page 2026-11-15)

Everything lives on the page "TASK-57.2 — Redesign the day sheet and Zmanim screen": https://www.figma.com/design/E1IFrxKcldXbXnvXy5Nzhd/?node-id=126-73. The production pages (Components, Screens — Light/Dark/Hebrew) are untouched, as in TASK-52.4. All colours, radii and spacing are bound to the existing variables; the Dark section carries the Dark mode.

Building blocks section (126:74), local components to fold into the Components page when the design is accepted:
- `Day sheet / Header` (set 119:905, Direction LTR/RTL): ‹ › day arrows, title, Hebrew date · city, optional clock note, optional Tonight line.
- `Day sheet / Day card` (set 115:404, Style Surface/Tonal × Direction): icon, title, subtitle, up to two `Day sheet / Key time` rows, highlight (tertiary), detail.
- `Day sheet / Key time` (set 119:911): label, Hebrew label, time, for candle lighting, havdalah and later fast times.
- `Day sheet / Calendar event row` (set 119:959): calendar-colour dot, title, time range.
- `Explore / Sheet zman row (State)` (set 126:76): copy of the production `Sheet zman row` with `State = Default | Next | Past` (NEXT badge, dimmed past rows). The production `Quick zman card` is not used by the redesign.

Frames: Light section 116:6979 — Shabbat Mevarchim 116:6980, ordinary weekday today 117:7269, Friday erev Shabbat with phone-calendar card 117:7642, Chanukah + Rosh Chodesh Friday 117:7996, Chol Hamoed Pesach + Omer 117:8397, today after sunset with Tonight card 117:8775, month with collapsed Shabbat peek 118:8607, collapsed weekday peek 128:4146, foldable two-pane panel 118:8949. Dark section 120:15718 — 120:15719, 120:15798, 120:16120, 120:16451, weekday peek 128:4457. Hebrew (RTL) section 126:75 — Shabbat Mevarchim 120:20026, ordinary weekday 120:20408, after sunset 122:3444.

Figma comments of 2026-11-15 (owner) resolved: chip row dropped everywhere, Tonight header line dropped, weekday collapsed frame added. The collapsed peek is ~185dp (first card), within today's 175–199dp.

Implementation notes for the task agent: `DayDetailContent` keeps one column with 16dp spacing; remove `DaySheetBadges`, `QuickZmanimCards`, `ShabbatTimeCard`, `ParshaSection`, `MoladSection` and fold them into a `DayCard` composable with `KeyTimeRow`; `HalachicTimesSection` rows get `next`/`past` flags from `nextSelectedZman` on today; remove Candle lighting and Havdalah from the selectable zmanim in Settings (migrate saved selections); add `DaySheetHeader` with the date stepping intent in `DayDetailViewModel`/`CalendarViewModel`; the Tonight state needs sunset-crossing detection on today plus the next day's `DayInfo`. When the design is accepted, move the building blocks into the Components page and the frames into the Screens pages, replacing the current day-sheet frames.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Product decisions recorded in this task
- [x] #2 Figma designs updated (light, dark, Hebrew)
- [x] #3 Implemented and verified on the emulator
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Implementation plan (task agent, 2026-12-15). Figma MCP is not authorized in this agent session, so the work follows the design text (points 1–10) and node descriptions recorded above.

State / view model (MVI):
- `DayDetailState` gains `isToday`, `cityName`, `hebrewLeading` (calendar-mode setting), `zmanRows: List<ZmanRow>` (zman + `ZmanRowStatus` Default/Next/Past), `dayCards: List<DayCardModel>` (built in the VM: Yom Tov/Chol Hamoed, Shabbat with parasha/special Shabbat/Mevarchim+molad, other holidays incl. Rosh Chodesh <month>, Chanukah, fasts, with "day n of m" from adjacent days; Omer; candle lighting / havdalah as key times on the first holy-day card) and `tonight: TonightModel?`.
- Next/past: on today only, rows dated as `selectedZmanimOn` does; past = before now, Next = first remaining (same rule as `nextSelectedZman`, limited to the day's own rows). Evening = today and now ≥ sunset: Tonight card from the next day's `DayInfo` (Hebrew date, Shabbat/Yom Tov/holidays, Omer day, Chanukah night, parasha, havdalah/candle lighting key times of the incoming day).
- While resumed on today, the VM re-evaluates at the next boundary (next row, sunset, midnight) so Next/Past/Tonight move on their own; stops when the boundary doesn't advance (fixed clocks in tests).
- `CalendarIntent.StepDay(days)`: select the adjacent day, scrolling the month pager when it leaves the browsed month. The Agenda panel shows the header without arrows (its selection is a list item).

UI (`DayDetailContent`, one column, 16dp spacing):
- Remove `DaySheetBadges`, `QuickZmanimCards`, `ShabbatTimeCard`, `ParshaSection`, `MoladSection`, `OmerSection`; add `DaySheetHeader` (‹ › arrows, title = weekday + leading date, line 2 = other date · city, "<city> time" note), `DayCard` (icon, title, subtitle lines, up to two `KeyTimeRow`s, tertiary highlight, detail; Surface or Tonal style), `KeyTimeRow` (label, Hebrew label in English UI, time).
- Order: day cards → times card (rows with Next badge / dimmed past, "All halachic times") → Tonight card (tonal) → My events → Phone calendar.
- Phone sheet: header only when expanded, its height following the sheet offset (not composed when collapsed); peek = drag handle + first card (measured), capped; plain day ≈185dp showing the top rows of the times card. Tablet/agenda panel: header always.
- Settings: Candle lighting and Havdalah leave the selectable list (`SELECTABLE_ZMAN_NAMES`), saved selections drop them on read (`parseSelectedZmanim`), row text "Shown in the day panel". The Zmanim screen keeps its full list.
- Strings in English and Hebrew per specs/TERMINOLOGY.md.

Tests: VM unit tests (next/past, evening Tonight, day cards incl. Mevarchim/molad, Rosh Chodesh, day n of m), CalendarViewModel StepDay, selection migration; Roborazzi: component snapshots of DayDetailContent for ordinary day, Friday, Shabbat Mevarchim, Yom Tov, Rosh Chodesh + Omer, evening, in EN/HE (light/dark for key states); existing calendar/foldable/store baselines re-recorded deliberately (collapsed peek, tablet panel). Then emulator verification per the brief.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
2026-12-15: Owner approved the revised Figma frames (comment threads of 2026-11-15 applied). Implementation authorized; agent spawned on branch task-57.2-day-sheet-redesign.

2026-12-16 — Implementation and verification (task agent).

Tested commit: 120fdd1 (implementation 3b2a274 + fix 120fdd1). `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` passed on 120fdd1: 1373 unit tests, 0 failures; lint clean; all baselines verify.

Figma: the Figma MCP server was not authorized in this agent session, so the frames were not opened; the implementation follows the design text (points 1–10), the node descriptions and the implementation notes above. The coordinator/owner should compare against the frames.

What changed:
- `DayDetailContent`: header (`DaySheetHeader`: weekday + leading date per the calendar-mode setting, other date · city, "<city> time", ‹ › arrows), day cards (`DayCard` + `KeyTimeRow`), times card with Next / dimmed Past rows on today, Tonight card (tonal) after sunset on today, then My events and Phone calendar. Removed `DaySheetBadges`, `QuickZmanimCards`, `ShabbatTimeCard`, `ParshaSection`, `MoladSection`, `OmerSection`.
- Card decisions in `DayCards.kt` (tested): Shabbat card first (Erev Shabbat on Friday with the coming parasha; Shabbat Mevarchim <month> with the molad line, special Shabbat as highlight), then Yom Tov / Chol Hamoed with day n of m over the whole festival (Pesach + Chol Hamoed, Sukkot + Hoshana Rabba), other observances (Rosh Chodesh <month>, the 30th naming the next month; Chanukah day n of 8; fasts by name), Omer. Candle lighting / havdalah go on the first Shabbat/Yom Tov card.
- `DayDetailViewModel`: zmanRows/dayCards/tonight/isToday/cityName/hebrewLeading; re-marks at the next boundary (selected zman, sunset, midnight) while resumed, and on resume only if a boundary passed.
- Phone sheet: header only when expanded, height and alpha following the sheet offset (not composed when collapsed); peek = handle + first card (day card measured, at least ~185dp, at most 42% of the window), plain day 185dp. Stepping with the arrows keeps the sheet expanded; the grid follows across months (`CalendarIntent.StepDay`). Tablet/foldable panel: header always. Agenda panel: header without arrows (its selection is a list item).
- Settings: Candle lighting and Havdalah removed from the selectable zmanim (`SELECTABLE_ZMAN_NAMES`); `parseSelectedZmanim` drops them from saved selections; row text "Shown in the day panel" / "מוצגים בחלונית היום". The Zmanim screen keeps its full list.
- Strings EN/HE added; "Calendar events" card renamed "Phone calendar" / "יומן הטלפון".

Tests: DayCardsTest (ordinary, Friday, Mevarchim, RC on Shabbat, 30th RC during Chanukah, Chanukah+RC Friday, Chol Hamoed + Omer, Friday of Chol Hamoed, Yom Tov, Tonight, Next/Past incl. night chatzot), DayDetailTodayTest (VM at noon / after sunset / other day), DayDetailSemanticsTest (headings, arrow labels, one stop per row, "Passed" state), CalendarMonthSwipeTest StepDay (Gregorian and Hebrew month), TerminologyTest migration. Roborazzi: new `day_panel_*` (ordinary today, Friday, Shabbat Mevarchim, Yom Tov, Rosh Chodesh + Omer, Chanukah + Rosh Chodesh Friday, evening) × EN/HE × light/dark, and `app_day_sheet_shabbat_peek_*` / `app_day_sheet_shabbat_expanded_*`; re-recorded deliberately: app_calendar*, app_drawer*, foldable_calendar/picker/agenda/font200, listdetail_month/agenda (panel), picker_go_to_date, settings_* (row text, list without Candle lighting/Havdalah). Tests waiting for the bare "Vayetzei" text now wait for the card's parasha line; the deep-link navigation test checks the back arrow, since the times card shares the Zmanim screen's title.

Emulator verification (Levana_Agent_Template_API_36_1 phone, Levana_Fold8_API_36_1 inner display; city Jerusalem, location denied): collapsed and expanded sheet; ‹ › stepping incl. across a month (Dec 30 → Jan 1) staying expanded, RTL arrows; Friday (Erev Shabbat + candle lighting); Shabbat Mevarchim (2026-12-05 Mevarchim Tevet + Chanukah, Hebrew; 2027-01-02 Mevarchim Shevat, English) with title and molad at peek height; Rosh Chodesh Shevat on Shabbat 2027-01-09 (note: that date is Rosh Chodesh, not Mevarchim); Pesach 2027-04-22 (Israel: day 1 of 7, havdalah); Chol Hamoed Friday + Omer day 1; Next marker on today; live midnight tick (the shown day dropped its marks and Tonight at 00:00); resume after a clock change re-marked rows; evening via Developer date override (2026-12-04 at 18:30: Tonight = 25 Kislev, Shabbat begins, Chanukah night 1, parasha, havdalah); Settings row text; foldable panel in EN light and HE dark with stepping. English light and Hebrew dark on device; all four variants in Roborazzi.

Limitations:
- TalkBack: enabled on the phone emulator, but adb-injected taps/swipes bypass explore-by-touch and TalkBack keyboard shortcuts were ignored, so a spoken walk-through could not be driven. Instead: accessibility node dump of the expanded evening sheet (reading order and labels) and DayDetailSemanticsTest (headings, labelled arrows, merged rows, past state). A manual TalkBack pass on a real device is still advisable.
- Emulator time set with `cmd alarm set-time` (no root); the evening check used the Developer date override plus that clock.
- Not implemented (per design, follow-ups): fast start/end times, Chanukah candle counts, tappable zman rows (TASK-57.7 / 57.31), Zmanim screen header/stepping (N2).
- Open design point: the Tonight card's key time is the incoming day's (e.g. Saturday's havdalah on Friday evening), without a day label.
- Drafts filed: DRAFT-1 walkthrough illustration still shows the removed quick tiles; DRAFT-2 widgets lose Candle lighting / Havdalah rows after the selection change. (First drafts in the repo; ids may collide with drafts from other branches at merge.)

Evidence: /Users/daniel/.paseo/evidence/task-57.2/ (phone_*, fold8_inner_*, settings_en_light_shown_in_day_panel.png, a11y_tree_evening_dec4_expanded.xml; *_small.png are reduced captures from the pre-fix build 3b2a274's code).

Store listing: the day sheet changes visibly in store screenshots 2 (Gregorian month with the collapsed sheet) and 5 (day sheet on erev Shabbat), and any shot showing the sheet behind the grid; the coordinator regenerates them at release with owner approval. Nothing under fastlane/ was touched.
<!-- SECTION:NOTES:END -->
