---
id: TASK-126
title: Choose Israel or Diaspora in the walkthrough and remove Auto-detect
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T13:42:16Z'
updated_date: '2026-12-21T21:08:20Z'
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
- [x] #1 The walkthrough asks Israel or Diaspora, preselected from the phone's time zone; leaving or skipping it saves the choice
- [x] #2 IsraelMode has only ISRAEL and DIASPORA; a time-zone change never changes the mode
- [x] #3 Migration: AUTO or unset is saved once as what it resolves to on the phone; explicit values kept; legacy is_in_israel still migrates; tested
- [x] #4 Settings offers only Israel and Diaspora; the AUTO strings are removed in English and Hebrew
- [x] #5 The walkthrough text no longer says the app follows Israel or the Diaspora automatically (English and Hebrew)
- [x] #6 The Yom Tov day count shows the mode, or the notes record why not
- [x] #7 dayinfo default documented; IsraelModeTest and the specs updated; emulator screenshots of the walkthrough page in English and Hebrew
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Model: IsraelMode { ISRAEL, DIASPORA } + IsraelMode.forZone(zone) (Israel exactly when the zone has Asia/Jerusalem's rules: the old AUTO rule, now only the preselection/default). resolveIsInIsrael goes; UserPreferences.isInIsrael = israelMode == ISRAEL. Default in UserPreferences: DIASPORA (dayinfo and tests override).
2. PreferencesRepository: read a missing/unknown stored value (only possible before the migration or after a clear) as forZone(device zone). New self-contained IsraelModeChoiceMigration (separate object, listed after IsraelModeMigration, so the legacy is_in_israel migration runs first and this one ends it in one of the two values): key absent or "AUTO" -> saved once as forZone(DeviceContext.realZone()); ISRAEL/DIASPORA kept. The zone is injected for tests.
3. Walkthrough: its own page "israel-diaspora" right after "zmanim-location" (the location page already carries an illustration, the location permission panel and Add city; a second decision there pushes it past the fold and mixes two choices). New FeatureScreen flag asksIsraelMode; a ChoicePanel (two radio rows, selectableGroup) under the body; the illustration is the day sheet's Pesach card that follows the choice ("Day 1 of 7 · Israel" + havdalah / "Day 1 of 8 · Diaspora" + candle lighting). State carries israelMode, loaded from preferences at start/replay; ChooseIsraelMode intent; saved when leaving that page (page change, Next, Skip, Finish/Get started). A new ID means existing users see this one page once after the update, preselected with their migrated value (recorded as an open question).
4. Remove AUTO: strings settings_israel_mode_auto* (EN/HE), the AUTO branch of israelModeSummary/IsraelModeDialog, SettingsState default. Dialog description becomes a neutral line about what the choice changes.
5. Day sheet: Observance gets israel: Boolean? set by buildDayCards(…, isInIsrael) for Pesach/Sukkot/Shavuot day counts (Rosh Hashana is 2 days everywhere, so no label); DayDetailScreen appends " · Israel"/" · Diaspora" (ישראל / חו״ל) to the day count. dayinfo prints it too.
6. walkthrough_days_body EN/HE no longer says automatically; remove the "detected automatically" chip string from the days illustration.
7. dayinfo: default israelMode = forZone(city zone) unless --israel/--diaspora/--set; help + README; DayInfoRender unchanged otherwise.
8. Tests: IsraelModeTest rewritten (forZone, migration cases incl. legacy chain, zone change never changes mode), WalkthroughViewModel tests for save-on-leave/skip, DayCards test for the label; Roborazzi: new walkthrough page EN/HE, re-record days page, settings israel_mode dialog, affected day-sheet baselines.
9. Specs: PROJECT_SPEC, ARCHITECTURE_SPEC; note on TASK-5-era text. Figma: record update or reason. Hebrew strings listed in notes.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Implementation (task-126-israel-walkthrough)

**Walkthrough: its own page, not on the location page.** New screen `israel-diaspora` right after `zmanim-location`. The location page already has its illustration, body, the location permission panel and Add city; a second decision there would push it past the fold and mix two choices. The page: title, body, then two radio rows (Israel / Diaspora, each with what it means) in the permission panel's container. Its illustration is the day sheet's real Pesach card for 15 Nisan 5787 and follows the choice ("Day 1 of 8 · Diaspora" + candle lighting / "Day 1 of 7 · Israel" + havdalah). The choice starts from the stored setting (a new install's is the phone zone's, saved by the migration), is saved when the page is left (Next, Back, swipe, Skip, Get started/Got it), and Skip saves the preselection even if the page was never reached. A replay starts from the current setting.
- Consequences to review: (a) a new ID means **existing users see this one page once after the update** (a single "Got it" page, preselected with their migrated value), as TASK-8's agenda page did. (b) The full first run is now **10 screens, so the bottom bar shows "n of 10" instead of dots** (ARCHITECTURE_SPEC rule: 10+ → counter); every full-run walkthrough baseline changed only in that. The screenshot helper now presses Next until the next page shows, because with the counter some pages scroll first (TASK-65 behaviour).
- The days page's "Israel · detected automatically" chip was removed (string `walkthrough_sample_auto_detect` deleted); `walkthrough_days_body` no longer says "automatically".

**AUTO removed.** `IsraelMode { ISRAEL, DIASPORA }`; `IsraelMode.forZone(zone)` (Israel exactly when the zone has Asia/Jerusalem's rules) is the preselection rule only. `resolveIsInIsrael` is deleted; `UserPreferences.isInIsrael` = `israelMode == ISRAEL`. A value not yet stored reads as `forZone(device zone)` (only before the migration runs, or after a test clears the store). Settings shows "Israel"/"Diaspora", the dialog offers the two with the description "Affects Yom Tov Sheni and Torah readings" (existing string). Removed `settings_israel_mode_auto`, `_auto_detected`, `_auto_description` (EN, HE).

**Migration** (`IsraelModeChoiceMigration` in PreferencesRepository.kt, a separate class appended after `IsraelModeMigration` in `produceMigrations`; nothing else in the migration list changed, for the TASK-125 merge): `israel_mode` unset or "AUTO" → saved once as `forZone(DeviceContext.realZone())`; ISRAEL/DIASPORA kept. The legacy `is_in_israel` migration runs first, so a manual switch keeps its value and an automatic one ends in the zone's value. Tested in IsraelModeTest (both orders of zone, legacy chain, saved-once).

**Day count shows the mode** (AC6): Pesach, Chol Hamoed Pesach, Sukkot, Chol Hamoed Sukkot, Hoshana Rabba and Shavuot day counts read "Day 1 of 7 · Israel" / "Day 2 of 8 · Diaspora" (Hebrew "יום 1 מתוך 7 · ישראל" / "· חו״ל"). Rosh Hashana (2 days everywhere), Chanukah and Rosh Chodesh are not labelled; Shavuot in Israel has no count, so no label. It fits the existing subtitle line (renders below). `DayCardModel.Observance.countsInIsrael`, set by `buildDayCards(…, isInIsrael)`; dayinfo prints it too.

**dayinfo:** default Israel mode is `IsraelMode.forZone` of the device's zone (the city's, or --device-city's) unless --israel/--diaspora/--set israelMode; help text and README updated.

**Specs:** PROJECT_SPEC (feature list, Device bullet), ARCHITECTURE_SPEC (DeviceContext, Israel/Diaspora, walkthrough registry + new page). TASK-5 and TASK-5.3 got a "Superseded by TASK-126" note.

**Figma: not updated.** The page is built only from existing components (permission panel container, OptionDialog radio rows, the day sheet's DayCard), and the Hebrew wording is still for the owner to review; a Figma draft for the Onboarding/Settings/day-sheet frames is in backlog/handover/TASK-126.md.

## Hebrew strings for the owner to review
- walkthrough_holidays_title: איך לנהוג בחגים?  (EN: Where do you keep the holidays?)
- walkthrough_holidays_body: ימים טובים, הדלקת נרות, הבדלה, קריאת התורה והתזכורות נקבעים לפי הבחירה. אפשר לשנות אותה בהגדרות.  (EN: Yom Tov, candle lighting, havdalah, Torah readings and reminders follow your choice. You can change it in Settings.)
- option labels (existing Settings strings): ארץ ישראל / חוץ לארץ
- walkthrough_holidays_israel_detail: יום טוב אחד וקריאת התורה של ארץ ישראל  (EN: One day of Yom Tov, Israeli Torah readings)
- walkthrough_holidays_diaspora_detail: יום טוב שני של גלויות  (EN: Two days of Yom Tov)
- walkthrough_days_body (end): …ימים טובים וצומות מותאמים לארץ או לחו״ל, לפי הבחירה שלכם.  (EN: …Yom Tov and fasts follow Israel or the Diaspora, as you choose.)
- sheet_count_israel / sheet_count_diaspora: ישראל / חו״ל  (EN: Israel / Diaspora). Note the Settings options say ארץ ישראל / חוץ לארץ; the short forms follow the task text.

## Store listing
Store listing: the walkthrough gains an "Where do you keep the holidays?" page (Israel / Diaspora), the days page loses its "detected automatically" chip and its body no longer says "automatically", and a full first run's indicator is now "n of 10" instead of dots.

## Verification (commit 7b4c5508)
- Full gate `:app:assembleDebug :app:testDebugUnitTest --rerun :app:lintDebug :app:verifyRoborazziDebug`: BUILD SUCCESSFUL, 1313 tests, 0 failures, 9 skipped; lint and checkScreenshotBaselines pass. Log: /tmp/TASK-126/gate-final.log.
- New/updated tests: IsraelModeTest (forZone; zone change never moves the choice; selected city never decides; Auto/unset migrated once in both zones; explicit kept; legacy chain), WalkthroughViewModelTest (preselected from the setting, saved on Next/Back/Skip/Finish, Skip before the page saves the preselection to the store, replay), WalkthroughSelectionTest (order; updated users get the page alone), WalkthroughLaunchTest (labelled radio rows), DayCardsTest (which counts are labelled), DayInfoReportTest (default mode, label text).
- Roborazzi baselines re-recorded only for WalkthroughScreenshotTest, SettingsScreenshotTest and FoldableScreenshotTest.settings (46 PNGs: 6 new walkthrough_israel_diaspora*, the rest only the indicator dots→"n of 10", the removed chip/text on the days page, and the Settings summary "Diaspora" instead of "Auto-detect (Diaspora)", which also shows behind the app-language dialog). Before/after copies: /tmp/TASK-126/baselines/{old,new}/. Looked at: walkthrough_israel_diaspora_en_light, _israel_he_dark, days page old/new, run_12, settings_dialog_israel_mode_he_dark, settings_dialog_app_language_en_light.
- WalkthroughScreenshotTest: walkThrough() now presses Next until the next page shows (pages that scroll with the counter), and runOfTwelve captures its 3rd page (it captured nothing once days moved to 4th, which checkScreenshotBaselines caught).
- dayinfo text: /tmp/TASK-126/before-brief.txt (before) and /tmp/TASK-126/dayinfo-render.txt (after): New York 2027-04-22 "Pesach · Day 1 of 8 · Diaspora | Candle lighting 20:25"; Jerusalem "Pesach · Day 1 of 7 · Israel | Havdalah 19:50", 04-23 "Chol HaMoed Pesach · Day 2 of 7 · Israel"; New York --israel "Day 1 of 7 · Israel".
- dayinfo --render day sheets: /tmp/TASK-126/render/ (EN/HE, Jerusalem/New York, 2027-04-22/23) and /tmp/TASK-126/render-ny-israel/.
- AC7 "emulator screenshots": per the coordinator's instruction no emulator was used; the walkthrough page in English and Hebrew is shown by the Roborazzi baselines walkthrough_israel_diaspora*_en_light / _he_dark (Robolectric native graphics). Not checked on a real device: fonts/insets and the DataStore migration on a real upgrade (covered by unit tests on the migration objects).

## Open questions for the owner
1. Existing users see the new page once after the update (new ID). Alternative: mark it seen for upgraded users so only new installs see it.
2. A full first run now shows "n of 10" instead of dots (spec rule). Raise PageIndicator.MAX_DOTS to 10 if dots are preferred.
3. Hebrew wording above, including ישראל / חו״ל on the day sheet vs ארץ ישראל / חוץ לארץ in Settings.

CI run 50887251786 passed on master (896fd0f8ab0ac682ae222f734f431422755c2f43).

Owner decisions (2026-12-21): existing users see the new Israel/Diaspora walkthrough page once after the update: yes, as implemented. The 'n of 10' counter instead of dots: yes, as implemented. Hebrew wording (ישראל/חו״ל on the day sheet vs ארץ ישראל/חוץ לארץ in Settings): to be decided by the terminology guide; follow-up pending.
<!-- SECTION:NOTES:END -->
