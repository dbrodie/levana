---
id: TASK-122
title: 'Day sheet: show fast begin and end times on the fast''s card'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T13:29:57Z'
updated_date: '2026-12-21T19:14:37Z'
labels:
  - zmanim
  - day-sheet
  - fasts
dependencies: []
priority: medium
ordinal: 135000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request from the TASK-121 halachic review, finding 5a (both reviewers): a fast's start and end times appear only in the optional "Fast day" notification (`DailyNotificationWorker.kt:251`, for tomorrow only). The day sheet's fast card shows only the fast's name, so a user who opens the app on a fast day can't see when it ends without knowing it is "Tzeit hakochavim". On the eve of Tisha B'Av there is no card before sunset.

## What to build
Show the fast's times on the fast's observance card in the day sheet, the same way candle lighting and havdalah sit on the Shabbat and Yom Tov card (`ui/daydetail/DayCards.kt` `buildDayCards` / `keyTimes`, `DayCardModel.Observance.keyTimes`):

- **Minor fasts** (Tzom Gedaliah, 10 Tevet, Ta'anit Esther, 17 Tammuz; also when postponed or brought forward): "Fast begins 05:16 · Fast ends 17:10" on the fast day's card.
- **Tisha B'Av** begins at the previous sunset:
  - On 9 Av's card: "Fast began <weekday> 19:27 · Fast ends 19:58". Name the weekday, because it started the evening before.
  - On the eve (8 Av, or Shabbat 9 Av when the fast is postponed): show "Fast begins 19:27" before sunset as well, e.g. on the Tonight card or as a Tisha B'Av entry for that evening. Pick the simplest placement that fits the existing card rules and say why in the plan.
- **Source of the times:** `ZmanimRepository.getFastTimes(date, location)`, for the same location and offset rules the card already uses for the selected city. Do not add a second fast-time calculation. Move or share it if the view model needs it in another form.
- **No dawn:** when 16.1° dawn is not reached (London, Manchester or Antwerp in early July), the start is null. Show the end only, with the start marked as not available (e.g. "Fast begins: —"), rather than inventing a time. The fallback rule is an open question for the owner (review finding 5c).
- Collapsed sheet: the fast times should be visible without expanding, as candle lighting is.
- Hebrew strings for every new label.

- **Fast end at 7.083° (owner decision 2026-12-21, option 2 of the review discussion).** Every fast in `getFastTimes` (the minor fasts and Tisha B'Av) ends at KosherJava `getTzaisGeonim7Point083Degrees()` instead of `czc.nightfall` (8.5°). This matches Hebcal's Diaspora minor fasts and the United Synagogue and Manchester Beth Din luachs to within 1–2 minutes (TASK-121 Fable report, finding 5b).
  - For Tisha B'Av, Hebcal uses 6.45°; 7.083° is deliberately used for every fast, for one rule.
  - Change it in `getFastTimes` only, so the card, the fast notification and `dayinfo` all get it. Shabbat and Yom Tov end, Tzeit hakochavim, lighting after nightfall and the Omer stay at 8.5°.
  - When 7.083° is not reached (white nights), fall back the same way the 8.5° nightfall does today, and test it.
  - Update the fast value tests from TASK-119.
  - Expected, 10 Tevet 2026 (20 Dec): London about 16:41 and Manchester about 16:42, where both luachs say 16:41 and 16:43. Check with `dayinfo`.

## Out of scope (separate review findings, owner rulings pending)
- Rounding of seconds (TASK-124).
- Yom Kippur: its Yom Tov card already shows candle lighting and havdalah; no change here.
- Agenda rows, widgets and notification wording.
- DRAFT-46 (postponed Tisha B'Av notices on Shabbat, Havdalah wording).
- Which location drives reminders (separate location design).

## Design
Check the Figma day-sheet frames (`specs/FIGMA.md`) for how key times look on the Shabbat card and reuse that row style. Update or add a Figma frame for a fast day only if the existing component doesn't cover it; record what was done.

## Verification
- `scripts/dayinfo`, which already prints a fast line: compare with the new card on 2026-12-20 Jerusalem (10 Tevet), 2027-08-11/12 Jerusalem (Tisha B'Av eve and day) and 2029-07-21/22 (postponed Tisha B'Av), plus 2026-07-02 London (no dawn).
- Emulator screenshots of the collapsed and expanded sheet, in English and Hebrew.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 On a minor fast day (incl. postponed/advanced) the fast's card shows Fast begins and Fast ends times from ZmanimRepository.getFastTimes, visible in the collapsed sheet
- [x] #2 On 9 Av the card shows when the fast began (with weekday) and when it ends; on the eve (8 Av, or Shabbat 9 Av when postponed) the start time is shown before sunset
- [x] #3 When dawn is not reached the start is shown as unavailable and the end is still shown; no invented time
- [x] #4 English and Hebrew labels; layout follows the existing key-time row style on the day sheet (Figma checked)
- [x] #5 Unit tests in DayCards tests cover minor fast, Tisha B'Av day and eve, postponed Tisha B'Av, and missing dawn; Roborazzi baseline for a fast-day sheet
- [x] #6 Verified against scripts/dayinfo output and on the emulator in English and Hebrew; evidence in task notes
- [x] #7 Every fast ends at 7.083° (getTzaisGeonim7Point083Degrees) on the card, in the fast notification and in dayinfo; Shabbat/Yom Tov end and Tzeit stay at 8.5°; tests updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Data: getFastTimes returns a FastTimes(start, end, startsDayBefore) model (domain/model) instead of a Pair; the end is KosherJava getTzaisGeonim7Point083Degrees for every fast (null on a polar day and where 7.083° isn't reached, the same fallback as the 8.5° nightfall). Callers (fast notification, dayinfo) updated. Shabbat/Yom Tov end, Tzeit and the Omer keep 8.5°.
2. Model: KeyTime gains weekday (DayOfWeek?) for 'Fast began, Wednesday'. New ZmanName constants FAST_BEGINS / FAST_BEGAN / FAST_ENDS (English + Hebrew), the same mechanism as Candle lighting/Havdalah.
3. buildDayCards takes fastTimesOn(date) (the VM passes getFastTimes for the selected city, displayCity, like getShabbatInfo). Minor fast: the fast card gets Fast begins · Fast ends. 9 Av (incl. postponed Sunday): Fast began, <weekday> · Fast ends.
4. Eve placement: a separate 'Erev Tisha B'Av' observance card (fast icon) on the day before, with Fast begins (today's sunset) and Fast ends, tomorrow. Why: the Tonight card only appears after sunset, too late; this mirrors the Friday Shabbat card (the coming observance with its start time) and needs no new card type. It goes first among the non-Torah cards, so on a weekday eve it is the first card and visible in the collapsed sheet. When the eve is Shabbat (9 Av Sunday, or postponed) the Shabbat card stays first (its havdalah), and the eve card is second.
5. UI: KeyTimeRow labels weekday times with a new sheet_weekday_time string (en + iw); start null shows the existing missing-time dash.
6. Tests: ZmanimRepository fast values at 7.083° (update TASK-119 tests, white-night fallback), DayCardsTest for minor fast, postponed/advanced, Tisha B'Av day and eve, postponed eve on Shabbat, no-dawn London; Roborazzi baselines for a minor fast, Tisha B'Av eve and day. Verify with dayinfo text and --render to /tmp/TASK-122/. No emulator (per coordinator instruction).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implemented on branch task-122-fast-times-card.

What changed
- ZmanimRepository.getFastTimes returns FastTimes(start, end, startsDayBefore) (new domain/model/FastTimes.kt) instead of a Pair. The end is getTzaisGeonim7Point083Degrees for every fast (minor fasts and Tisha B'Av), null on a polar day and where 7.083° isn't reached (same fallback as the 8.5° nightfall). Tzeit, Shabbat/Yom Tov end, lighting after nightfall and the Omer stay at 8.5° (getZmanim/havdalah untouched; test asserts Tzeit unchanged on fast days). The fast notification (fastReminders) and dayinfo read the new end.
- buildDayCards(day, nextDay, dayInfoOn, fastTimesOn): the fast's Observance card gets key times Fast begins · Fast ends; on 9 Av (incl. postponed Sunday) Fast began, <weekday> · Fast ends. The day before a fast that starts at sunset gets an 'Erev Tisha B'Av' / 'ערב תשעה באב' card (fast icon) with Fast begins (that evening's sunset) and Fast ends, tomorrow; it leads the non-Torah cards. The VM passes getFastTimes for displayCity, the same location as getShabbatInfo.
- KeyTime.weekday + string sheet_weekday_time (en, iw); keyTimeLabel() shared by KeyTimeRow and dayinfo. New ZmanName constants FAST_BEGINS/FAST_BEGAN/FAST_ENDS (Hebrew: תחילת הצום / סוף הצום). A missing start shows the existing '--:--' dash.
- Design: the rows reuse KeyTimeRow (Figma 'Day sheet / Key time', the Shabbat card's candle-lighting row) inside the existing Day card; no new component needed, Figma not edited.

Tests: DayCardsTest (minor fast first card; advanced Ta'anit Esther 2028-03-09 and postponed Tzom Gedaliah 2028-09-24; Tisha B'Av day with weekday; eve 2027-08-11; postponed eve on Shabbat 2029-07-21 and the Sunday fast; London 2026-07-02 no dawn). ZmanimRepositoryTest: TASK-119 fast tests now at 7.083°; every fast ends before 8.5° Tzeit, which is unchanged; 10 Tevet 2026 London 16:41, Manchester 16:42. ZmanimHighLatitudeTest: Reykjavik 17 Tammuz 2026-07-02 white night, no 7.083° end (null, like getTzaitTime). DayInfoReportTest expectations updated. Roborazzi: new baselines day_panel_fast_day, day_panel_tisha_bav_eve, day_panel_tisha_bav (en_light, he_dark); no existing baseline changed.

Verification (dayinfo, /tmp/TASK-122/dayinfo.txt, batch /tmp/TASK-122/batch.txt)
- Jerusalem 10 Tevet 2026-12-20: card Fast begins 05:16:32 · Fast ends 17:11:26 (Tzeit 17:18:40 unchanged).
- Jerusalem 2027-08-11: Erev Tisha B'Av · Fast begins 19:27 · Fast ends, tomorrow 19:57; fast notification 'Begins 19:27 · Ends 19:57'. 2027-08-12: Fast began, Wednesday 19:27 · Fast ends 19:57 (Tzeit 20:04).
- Jerusalem 2029-07-21 (Shabbat 9 Av): Shabbat card (havdalah 20:23), then Erev Tisha B'Av · Fast begins 19:42 · Fast ends, tomorrow 20:15. 2029-07-22: Fast began, Saturday 19:42 · Fast ends 20:15.
- London 2026-07-02: Fast begins --:-- · Fast ends 22:18:31.
- 10 Tevet 2026-12-20 fast end: London 16:41:19, Manchester 16:42:21 (luachs 16:41 / 16:43).
- Renders (peek and expanded, en and he): /tmp/TASK-122/render/ (b01-b02 Jerusalem 10 Tevet en/he, b03-b04 Tisha B'Av eve and day en/he, b05 postponed, b06 London no dawn).

Gate: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug passed (log /tmp/TASK-122/gate.log).

Limitations / open
- No emulator screenshots (AC #6, #4 left unchecked): by the coordinator's instruction verification is on the JVM (Roborazzi + dayinfo --render), which covers the day sheet's look. Figma was not opened; the existing Key time row was reused.
- On a Shabbat eve of Tisha B'Av the Erev card is second, so it isn't in the collapsed peek (handover draft).
- No-dawn fallback stays an open owner question (review finding 5c); the start is shown as unavailable.
- Handover: backlog/handover/TASK-122.md (1 draft).

Coordinator: AC4 and AC6 are met under the updated AGENTS.md verification rule. JVM renders (/tmp/TASK-122/render/) replace emulator screenshots for a screen-only change, and the existing key-time row needed no Figma change. The handover draft (Erev Tisha B'Av on Shabbat not visible in the collapsed sheet) was appended to DRAFT-46, which covers the same case.

CI run 50876730906 passed on master (7a0d8da78c28f6a41566e06bc2057a69c9f5635c).
<!-- SECTION:NOTES:END -->
