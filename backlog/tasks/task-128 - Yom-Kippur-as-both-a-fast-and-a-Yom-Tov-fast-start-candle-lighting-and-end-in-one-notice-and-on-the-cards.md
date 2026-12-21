---
id: TASK-128
title: >-
  Yom Kippur as both a fast and a Yom Tov: fast start, candle lighting and end
  in one notice and on the cards
status: To Do
assignee: []
created_date: '2026-12-21T21:08:20Z'
updated_date: '2026-12-21T21:10:43Z'
labels:
  - notifications
  - halacha
  - fasts
dependencies: []
priority: medium
ordinal: 145000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decision (2026-12-21, from the TASK-121 review): Yom Kippur must be handled as a fast as well as a Yom Tov. It has its own times: candle lighting, the fast's start, and its end.

## What the app does now
From `scripts/dayinfo 2027-10-10 2027-10-11 --city "New York" --all-reminders`:
- **Erev Yom Kippur card:** only "Candle lighting 18:05". There is no fast start; sunset (18:23) appears only in the Times list.
- **Yom Kippur card:** "Havdalah 19:02", with nothing saying the fast ends then.
- **Candle-lighting notice (08:00):** "Candle lighting at 18:05 · Yom Tov ends 19:02".
- **Holiday notice:** "Today is Erev Yom Kippur · Yom Kippur begins tonight".
- **Fast notices:** none. `ZmanimRepository.getFastTimes` knows only 17 Tammuz, Tisha B'Av, Tzom Gedalya, 10 Tevet and Ta'anit Esther, so `fastReminders` (`DailyNotificationWorker.kt`) never announces Yom Kippur.

## Design
1. **Times.** `getFastTimes` (or a Yom Kippur model next to it) returns:
   - candle lighting on the eve (the existing local-custom time);
   - the fast's start, which is sunset on the eve, as for Tisha B'Av;
   - the end, which is the same rule as the end of Shabbat and Yom Tov (havdalah). It is **not** the minor-fast end (7.083°). It follows the preset chosen in the finding 8 work. Some luachs add a few minutes for Yom Kippur; the presets research confirms which.
2. **One notice on the eve.** Use one notice, not separate candle-lighting, holiday and fast notices that each say part of it. For example: "Yom Kippur begins tonight · Candle lighting 18:05 · Fast begins at sunset 18:23 · Ends 19:02". Also:
   - Wording follows the TASK-123 rules: today, tonight or has begun, decided from the posting moment.
   - If the user has only some of the categories on (candle lighting, holidays, fasts), any one of them is enough to get this notice. Record the rule.
   - "Yom Tov ends" becomes "Yom Kippur ends" / "צאת יום הכיפורים".
3. **Cards.**
   - Erev Yom Kippur shows candle lighting **and** "Fast begins" (sunset), like the Erev Tisha B'Av card from TASK-122.
   - Yom Kippur shows the end as the fast's end and havdalah, in one row, not two.
4. **Erev Yom Kippur is not a fast day.** It must never be labelled or announced as one.
5. **Yom Kippur on Shabbat** (e.g. 5785, Sat 12 Oct 2024): the texts mention Shabbat where the other Shabbat-and-Yom-Tov texts do. Candle lighting is unchanged, since it is lit on Friday as usual. Test this case.
6. **Consistency with Tisha B'Av.** Both begin at sunset, so use the same "fast begins" wording on both cards and in both notices.

Out of scope here (possible drafts): the havdalah rules after Yom Kippur (a flame that stayed lit; besamim only on Shabbat), kapparot, and the eve's meal (seudah mafseket) reminder.

Depends on the presets decision (finding 8) only for which end rule applies; build it against the shared end-of-Yom-Tov function so it follows automatically.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 On the eve one notice gives candle lighting, the fast's start (sunset) and the end, worded by the TASK-123 rules; no other notice for that evening contradicts it
- [ ] #2 The Erev Yom Kippur card shows candle lighting and Fast begins; the Yom Kippur card shows one end row (fast end / havdalah)
- [ ] #3 The end uses the shared end-of-Shabbat-and-Yom-Tov rule, never the minor-fast 7.083° end
- [ ] #4 Erev Yom Kippur is never shown or announced as a fast
- [ ] #5 Tests cover a weekday Yom Kippur, Yom Kippur on Shabbat (2024), posting in the morning and after sunset on the eve, and each notification category on its own; English and Hebrew
<!-- AC:END -->
