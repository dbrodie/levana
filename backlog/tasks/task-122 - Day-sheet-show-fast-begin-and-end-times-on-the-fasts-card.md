---
id: TASK-122
title: 'Day sheet: show fast begin and end times on the fast''s card'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T13:29:57Z'
updated_date: '2026-12-21T18:52:12Z'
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
- [ ] #1 On a minor fast day (incl. postponed/advanced) the fast's card shows Fast begins and Fast ends times from ZmanimRepository.getFastTimes, visible in the collapsed sheet
- [ ] #2 On 9 Av the card shows when the fast began (with weekday) and when it ends; on the eve (8 Av, or Shabbat 9 Av when postponed) the start time is shown before sunset
- [ ] #3 When dawn is not reached the start is shown as unavailable and the end is still shown; no invented time
- [ ] #4 English and Hebrew labels; layout follows the existing key-time row style on the day sheet (Figma checked)
- [ ] #5 Unit tests in DayCards tests cover minor fast, Tisha B'Av day and eve, postponed Tisha B'Av, and missing dawn; Roborazzi baseline for a fast-day sheet
- [ ] #6 Verified against scripts/dayinfo output and on the emulator in English and Hebrew; evidence in task notes
- [ ] #7 Every fast ends at 7.083° (getTzaisGeonim7Point083Degrees) on the card, in the fast notification and in dayinfo; Shabbat/Yom Tov end and Tzeit stay at 8.5°; tests updated
<!-- AC:END -->
