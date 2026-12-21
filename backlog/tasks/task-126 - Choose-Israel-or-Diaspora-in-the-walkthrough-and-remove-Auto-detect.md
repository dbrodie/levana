---
id: TASK-126
title: Choose Israel or Diaspora in the walkthrough and remove Auto-detect
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T13:42:16Z'
updated_date: '2026-12-21T18:52:12Z'
labels:
  - holidays
  - walkthrough
  - settings
  - store-listing
dependencies: []
priority: high
ordinal: 143000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-121 halachic review, finding 4 (both reviewers). The owner decided: choose Israel or Diaspora in the walkthrough, show the choice, and remove Auto.

## Problem
`IsraelMode` defaults to AUTO, which means "Israel exactly when the phone's time zone is Israel's". It is re-evaluated on every read (`device/DeviceContext.kt` `resolveIsInIsrael`, `PreferencesRepository.kt:164-175`). Nothing tells the user when the answer changes:
- A Diaspora visitor whose phone switches to Israel time loses the second day of Yom Tov in the app (Pesach 2027: "Day 1 of 7 · Havdalah" instead of "Day 1 of 8 · candle lighting").
- An Israeli abroad gains the second day, and gets the Diaspora parasha in the weeks the readings differ.
- Everything follows the mode: holidays, candle lighting and havdalah, parasha, reminders and widgets.

The explicit Israel and Diaspora settings already work and are always obeyed.

## Design
1. **Walkthrough:** a choice on the location page ("Halachic times for where you are"), or its own page right after it if it doesn't fit. Pick one and record why.
   - The question: "Where do you keep the holidays?" / "איך לנהוג בחגים?" (final Hebrew wording to review). Two options:
     - Israel: one day of Yom Tov, Israeli Torah readings
     - Diaspora: two days of Yom Tov
   - The answer is preselected from the phone's time zone (the current AUTO rule), so most users just continue.
   - The choice is saved as the setting when the user leaves the page. Skipping the walkthrough saves the preselected value.
   - Update `walkthrough_days_body`, which says holidays "follow Israel or the Diaspora automatically", in English and Hebrew.
2. **Remove AUTO:**
   - `IsraelMode` becomes ISRAEL or DIASPORA. `resolveIsInIsrael` reduces to the stored value, so the time zone no longer decides anything after the first choice.
   - Remove the AUTO strings (`settings_israel_mode_auto*`, EN and HE) and the AUTO branch of the settings dialog (`ui/settings/SettingsDialogs.kt:132-166`, `SettingsState.kt`).
   - Settings shows "Israel" or "Diaspora" and offers just the two.
3. **Migration (DataStore):**
   - A user on AUTO, or with no key, gets what AUTO resolves to on the phone at migration time, saved once. Nothing changes for them on the day of the upgrade.
   - Explicit ISRAEL or DIASPORA is kept.
   - The existing legacy `is_in_israel` migration (`PreferencesRepository.kt:524-536`) must still end in one of the two values.
4. **Show the choice:** the Yom Tov and Chol HaMoed day count on the day sheet reads "Day 1 of 7 · Israel" / "Day 2 of 8 · Diaspora" (Hebrew "ישראל" / "חו״ל"). Do this only if it fits the existing card text without clutter; otherwise record why it was left out.
5. **Tools and specs:**
   - `scripts/dayinfo`: `--israel` and `--diaspora` stay. Its default (today AUTO from the location's zone) becomes "Israel when the location's zone is Israel's", the walkthrough's preselection rule, and is documented.
   - Update `IsraelModeTest`, `tools/DayInfoReport.kt`, the PROJECT_SPEC and ARCHITECTURE_SPEC text on Israel/Diaspora detection, and the TASK-5-era notes saying the device zone decides.

## Related
- DRAFT-48 (My location) loses its open question "should Israel/Diaspora follow My location?"; this task answers it with no.
- TASK-125 (candle-lighting customs) follows the place, not this mode.

## Store listing
Store listing: the walkthrough gains an Israel/Diaspora choice and its text about automatic detection changes.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The walkthrough asks Israel or Diaspora, preselected from the phone's time zone; leaving or skipping it saves the choice
- [ ] #2 IsraelMode has only ISRAEL and DIASPORA; a time-zone change never changes the mode
- [ ] #3 Migration: AUTO or unset is saved once as what it resolves to on the phone; explicit values kept; legacy is_in_israel still migrates; tested
- [ ] #4 Settings offers only Israel and Diaspora; the AUTO strings are removed in English and Hebrew
- [ ] #5 The walkthrough text no longer says the app follows Israel or the Diaspora automatically (English and Hebrew)
- [ ] #6 The Yom Tov day count shows the mode, or the notes record why not
- [ ] #7 dayinfo default documented; IsraelModeTest and the specs updated; emulator screenshots of the walkthrough page in English and Hebrew
<!-- AC:END -->
