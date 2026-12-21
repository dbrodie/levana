---
id: TASK-125
title: >-
  Candle lighting by local custom: per-place minutes, plag check, basis shown
  with the time
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T13:41:19Z'
updated_date: '2026-12-21T20:48:27Z'
labels:
  - zmanim
  - candle-lighting
  - halacha
  - store-listing
dependencies: []
priority: high
ordinal: 138000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-121 halachic review, finding 3 (both reviewers), and a follow-up design. The owner asked for this task; don't start it yet.

## Problem
- Candle lighting uses one global offset, `UserPreferences.candleLightingOffset`, default 18, with a 10–60 slider (`PreferencesRepository.kt:160`, `SettingsDialogs.kt:214-240`, `ZmanimRepository.kt:32,107-117`).
- Jerusalem shows 16:23 where Hebcal, Chabad, MyZmanim and Kipa show 16:01–16:06 (a 40-minute custom); Haifa shows 16:21 against 16:09–16:13 (30).
- The number belongs to no place. A Tel Aviv user with 20 who looks at Jerusalem, or spends Shabbat there, sees 20.
- A setting of 60 in a London winter gives a lighting time before plag hamincha.
- No time says how many minutes it uses.

## How others do it
- **Hebcal** (`@hebcal/core` `calendar.js` `checkCandleOptions` / `overrideIsraelCandleMins`): the default is 18. In Israel, while the number is still 18, it uses the city's value:
  - GeoNames 281184 Jerusalem: 40
  - 294801 Haifa: 30
  - 293067 Zikhron Ya'akov: 30
  - the rest of Israel: 20

  Any other number the user sets applies everywhere. These are the same GeoNames IDs Levana uses.
- **Chabad.org:** each city has its own number, with the footnote "candle lighting times listed are N minutes before sunset". The custom tool offers "Use default for this location" or a number.
- **MyZmanim:** each city has its own number, shown as "40 minutes before sunset [Change]".
- **Kipa:** Jerusalem and Petach Tikva 40; Haifa, Safed and most localities 30; Tel Aviv and some central and southern cities 20. It notes candle lighting is a local custom, not a calculation.
- **The OU website:** one global 18.

## City → minutes table
Places are matched by municipal boundary (see the matching subtask). Tel Aviv and Bnei Brak are separate rows, so either can be set apart from "rest of Israel".

| Place | Minutes | Sources | Note |
|---|---|---|---|
| Jerusalem (municipality) | 40 | all | |
| Petach Tikva | 40 | Chabad, MyZmanim, Kipa, OU (Enkin) | Hebcal says 20 |
| Haifa | 30 | all | |
| Zikhron Ya'akov | 30 | Hebcal, Chabad, MyZmanim | |
| Safed | 30 | Chabad, MyZmanim, Kipa | Hebcal says 20 |
| Tel Aviv | 20 | Hebcal, Kipa | Chabad and MyZmanim say 22; a separate row so it can change |
| Bnei Brak | 20 | Hebcal | Chabad, MyZmanim and Kipa say 20–22; a separate row so it can change |
| Rest of Israel | 20 | Hebcal, Torah Tidbits | Mevaseret, Ma'ale Adumim, Giv'at Ze'ev and Beitar fall here, as at Hebcal |
| Everywhere else | 18 | Hebcal, Chabad, OU | UK 15 at MyZmanim and the United Synagogue; 18 lights earlier, the safe side |

Kfar Chabad (30, Chabad only) is not included.

## Design
- **The setting** becomes `CandleLightingSetting { LocalCustom; Own(minutes) }`.
  - Settings row "Candle lighting time" / "זמן הדלקת נרות". The dialog has "Follow local custom" or "Use my own number", and the slider appears only for the second.
  - An own number applies everywhere, as at Hebcal and Chabad. There is no per-city override.
- **The minutes belong to the place being computed.** `CandleLightingCustoms.minutesFor(location)` resolves them for every caller that already passes a place: day sheet, month chips, agenda, Zmanim screen, Today widget, `ReminderAlarmPlan`. This works with any outcome of DRAFT-48 (My location).
- **The custom follows the place, not the user's Israel or Diaspora mode.** A Diaspora visitor in Jerusalem gets 40.
- **Migration** (Hebcal's rule): a missing key or exactly 18.0 becomes `LocalCustom`; any other value becomes `Own(value)`, kept. Done as a DataStore migration.
- **Plag rule:** the time shown is the later of (sunset − minutes) and plag hamincha, labelled "At plag hamincha". Only an own number can trigger it.
- **The basis is shown with the time** on the Shabbat/Yom Tov card and the agenda:
  - EN "40 min before sunset", "At plag hamincha", "After nightfall"
  - HE "40 דק׳ לפני השקיעה", "בפלג המנחה", "לאחר צאת הכוכבים"

  `ShabbatInfo` gains the minutes and a basis: `BeforeSunset(n)`, `AtPlag` or `AfterNightfall`. Notification text stays as it is.
- **Candle lighting and havdalah are removed from the full Zmanim screen.**
  - TASK-57.2 already removed them from Settings → Halachic times, the day sheet's time list and the Zmanim widget. The Zmanim screen (`getZmanim`) is the last place.
  - Havdalah goes too, because it repeats the Tzeit hakochavim row.
  - Agenda taps on candle lighting, Shabbat and havdalah open the day (`onShowDay`), not the Zmanim screen.

## Subtasks
1. The customs resolver and municipal boundaries
2. The setting, migration and engine
3. The settings UI and the basis label
4. Remove candle lighting and havdalah from the Zmanim screen

## Store listing
The Jerusalem Friday Shabbat card changes, for example 16:23 becomes about 16:01. That card is in the store screenshots and walkthrough images (Friday 2026-11-20, Jerusalem).

Store listing: Jerusalem candle-lighting time and the new "40 min before sunset" line change on the Shabbat card in the store screenshots and walkthrough.

Design scratch from the follow-up: the TASK-121 Fable review `.review/` (`survey-other-apps.md`, `sources-chabad-myzmanim-ou.md`) in worktree /Users/daniel/.paseo/worktrees/15o7vaq5/task-121-review-fable.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 With the default setting each place gets its custom minutes from the table (Jerusalem 40, Petach Tikva 40, Haifa 30, Zikhron Ya'akov 30, Safed 30, Tel Aviv 20, Bnei Brak 20, rest of Israel 20, elsewhere 18) on every surface: screens, widgets and reminders
- [x] #2 A user's own number applies everywhere; existing users keep any value other than 18; 18 becomes local custom
- [x] #3 No candle-lighting time is ever shown before plag hamincha
- [x] #4 The Shabbat/Yom Tov card and agenda show the basis (N min before sunset / At plag / After nightfall) in English and Hebrew
- [x] #5 Candle lighting and havdalah no longer appear in the Zmanim screen list
- [x] #6 Specs updated (PROJECT_SPEC candle-lighting default)
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Coordinator: all subtasks 125.1-125.4 Done with CI passing on master (125.3: run 50894322152). Checked on master: dayinfo 2026-12-25 gives Jerusalem 40, Bnei Brak 20, New York 18 min under local custom; widgets (TodayWidgetSnapshot, WidgetRefreshing) and reminders (ReminderAlarmPlan) pass prefs.candleLighting into ZmanimRepository, which clamps to plag; PROJECT_SPEC line 17 describes the default. Follow-up drafts: DRAFT-52..59 as recorded in the subtasks.
<!-- SECTION:NOTES:END -->
