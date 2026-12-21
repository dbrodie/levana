---
id: DRAFT-48
title: >-
  One "My location" for reminders and widgets: never use the time-zone city once
  the user chose a place
status: Draft
assignee: []
created_date: '2026-12-21T13:38:21Z'
labels:
  - location
  - notifications
  - widgets
  - ux
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-121 halachic review, finding 2 (both reviewers), and a follow-up analysis of the location state machine. The owner asked for this draft to work from later.

## Problem
Without location permission, reminders (candle lighting, fasts, Omer), the Today and Zmanim widgets are computed for the **largest city of the phone's time zone** (`assets/geonames/zones.tsv`, `CityRepository.defaultForTimeZone`). This happens even when the user has added and selected their own city. The screens use the selected city, so screen and notification disagree. Notifications never name the place.

Checked with `scripts/dayinfo`, 25–26 Dec 2026:

| Situation | Screens show | Reminders and widgets use |
|---|---|---|
| Miami, no permission, Miami selected | Shabbat ends 18:14 | New York: Shabbat ends 17:20, **54 min early** |
| Montreal (zone Toronto) | Candle lighting 15:57 | Toronto: 16:27, after Montreal's sunset |
| Says no to location in the walkthrough, adds Miami there | Still "New York" with a location icon (adding doesn't select) | New York |
| Permission granted, location services off | The zone city, silently, indefinitely | The same |
| Turns permission off after months of GPS | Drops from Brooklyn to "New York" silently | The same |
| Flies NY→LA without opening the app | — | NY coordinates in LA's zone: alarms up to 3 h off. ZoneMismatch is silent under 4 h |

Also Cape Town gets Johannesburg's times (62 min early), Cleveland New York's (29 min), Manchester London's (30 min in summer), and Haifa and Bnei Brak Jerusalem's.

## How it happened
- **Before TASK-5,** the selected city drove reminders, and adding a city selected it. Browsing broke it: a New York user who opened Jerusalem got Jerusalem's alarms, morning ones at 02:00.
- **TASK-5** (owner-agreed 2026-10-29, merged 6afbf08) set the rule "the device decides everything; the selected city is a display lens only". The widgets followed in TASK-9.3 (5907caeb), and TASK-5.4 made adding a city stop selecting it.
- **The flaw:** "device position" mixes a **measurement** (a GPS fix) with a **guess** (the zone city). The guess was meant only for "nothing known at all", yet it beats a city the user chose.
- **The gaps in the reviews:** TASK-5's case table only covered travellers and browsers, with an accurate position. The 2026-12-16 state-machine review checked that the code follows the rule, not whether the rule is right.
- **The walkthrough** invites "add the cities you care about" (`walkthrough_strings.xml:22`), which has no effect on reminders.

## Current state (file references)
- **Permission:** fine and coarse are treated the same (`LocationService.kt:56`).
- **The stored fix:** a single `CURRENT_LOCATION` with no timestamp. It is ignored without permission and re-zoned to the device zone on every read (`PreferencesRepository.kt:153-158`).
- **Refresh:**
  - only on app resume, at most once per 60 s (`AppStartupEffects.kt:68`, `ShellViewModel.kt:42`), and on a grant;
  - only after a move of more than 500 m (`PreferencesRepository.kt:283`);
  - a last-known fix under 2 min old is accepted (`LocationFix.kt:67`);
  - no background refresh.
- **Display city:** the active saved city, else `currentLocation` (`UserPreferences.kt:55`). It is used by the month, agenda, day sheet and Zmanim screen.
- **Device position:** used by the Today widget (`TodayWidgetSnapshot:56`), the Zmanim widget (`ZmanimWidgetSnapshot:48`), candle and Omer alarms (`ReminderAlarmPlan:161`, `NotificationAlarmRebuilder:59`), and fast notices (`DailyNotificationWorker:68`).
- **Israel or Diaspora:** since TASK-126 this is the user's own setting (chosen in the walkthrough, no Auto-detect); `resolveIsInIsrael` is gone, so it does not follow My location.

## Proposed design: one "My location"
"My location" drives reminders, both widgets and the default view. It is exactly one of:

| State | My location | Shown as |
|---|---|---|
| Permission with a fix | GPS | "Current location · Brooklyn" |
| The user picked a city | That city | "Miami" |
| Neither | The zone estimate | "New York (from time zone) · set your city" |
| GPS chosen, then permission turned off or no fix | The last fix, named | "Brooklyn (last known)" plus a prompt |

**Rules:**
- The zone estimate is used only when the user has given nothing. Any chosen city beats it.
- The first city added without permission automatically becomes My location.
- The drawer selection stays a browsing lens, keeping TASK-5's protection against the Jerusalem-browsing bug. My location gets a home badge, and other rows read as "viewing".
- Every reminder names the place: "Candle lighting in Miami at 17:18 · Shabbat ends 18:14". Widgets name it, with "(estimate)" when it is the zone estimate.

**Touchpoints:**
- Walkthrough: "Use my location" or "Choose my city", which opens the picker and sets My location.
- Cities settings: one radio choice, "Used for reminders & widgets".
- The drawer badge.
- Notification text and widget headers.

**Migration:**
- Permission granted → GPS.
- No permission with an active saved city → that city.
- No permission, saved cities but none active → zone estimate plus a one-time "Which city should reminders use?".
- Nothing saved → zone estimate.

**Possible task breakdown:**
1. **Data (M):** a `myLocation` preference (GPS or a saved id), and a resolver that returns the position plus its source (fix, city, estimate, last-known). `DeviceContext.position` reads it. Update `DeviceVsDisplayCityTest`, the alarm and worker tests, and PROJECT_SPEC "Device and Selected City" and ARCHITECTURE `DeviceContext`/`displayCity`.
2. **UI (M):** the Cities radio, the drawer badge, the walkthrough "Choose my city" step, auto-assign on first add, and making the zone estimate visible. This closes the leftover in TASK-57.34.
3. **The place name in notifications and widgets (S),** English and Hebrew.
4. **Permission turned off and stale fixes (S–M):** keep the last fix with a label, and store `takenAt`. On a zone change with a fix that doesn't fit, use the estimate and post "Open Levana to update your location".
5. **Migration and the one-time question (S).**
6. **TASK-41** (a separate city per widget): make it optional, or drop it.

**Related:**
- Per-city candle-lighting custom (finding 3): its minutes follow the place being computed, so it is compatible.
- Israel or Diaspora: settled by TASK-126 (the user chooses it; it does not follow My location).
- DRAFT-47: the negative-elevation crash on GPS fixes.

## Open questions, each with a recommended answer
1. **Does the browsed city reset to My location on each app start?** Recommended: no, it stays, and the badge makes it clear.
2. **When permission is turned off, keep the last fix or use the zone estimate?** Keep the last fix, labelled "last known".
3. **When My location is in another zone than the phone (home Jerusalem, phone on New York time):** fire at the true time for that place, show it in the phone's clock, name the place, and add an in-app note.
4. **With GPS granted, may the user still pin a city** (for example a commuter)? Yes; it is the same radio choice.

The analysis's scratch output is in /tmp/loc-analysis/ (dayinfo2.txt).
<!-- SECTION:DESCRIPTION:END -->
