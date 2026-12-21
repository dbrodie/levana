---
id: TASK-129
title: >-
  Wording: ארץ ישראל / חוץ לארץ everywhere, fixed-minutes candle choice, holiday
  notice 'On the eve'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T21:13:16Z'
updated_date: '2026-12-21T21:37:29Z'
labels:
  - ui
  - i18n
  - terminology
dependencies: []
priority: medium
ordinal: 146000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decisions (2026-12-21) on three wording questions from TASK-126, TASK-125.3 and TASK-123.

1. **Israel / Diaspora in Hebrew** (TASK-126): use **ארץ ישראל / חוץ לארץ** everywhere: Settings, the walkthrough page and its sample card, and the day sheet's festival count. The count now reads e.g. "יום 2 מתוך 8 · חוץ לארץ" instead of "· חו״ל" (strings sheet_count_israel / sheet_count_diaspora), and "ארץ ישראל" instead of "ישראל". English stays Israel / Diaspora. Add a row to specs/TERMINOLOGY.md so this is the rule from now on: in Hebrew, the halachic distinction is always ארץ ישראל / חוץ לארץ, never ישראל on its own or חו״ל.
2. **Candle-lighting setting, second choice** (TASK-125.3): Hebrew **"מספר דקות קבוע"** replaces "מספר משלי". English becomes **"A fixed number of minutes"** instead of "Use my own number". Update the Settings row summary to match if it uses the old words (e.g. "My own: N min before sunset, everywhere"), keeping its meaning: the same minutes everywhere. Add both to TERMINOLOGY.md.
3. **Holiday notice at 0 days before** (TASK-123): TASK-123 made 0 mean the eve, before sunset (every announced holiday begins at night). The Settings → Notifications → Holidays "Days before" stepper still shows "On the day" at 0. Give holidays their own string: **"On the eve" / "בערב החג"**. Personal-event reminders (birthdays, yahrzeits) keep "On the day" (`event_reminder_on_the_day`), since that is still correct for them. `holidayDaysBeforeLabel` in `ui/settings/SettingsStepperLabels.kt` is the place.

Check every place each string appears, including dayinfo output, the walkthrough, widgets and notification texts, and the Figma notes in the handover if a design frame shows the old words.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Hebrew uses ארץ ישראל / חוץ לארץ in Settings, the walkthrough and the day sheet count; TERMINOLOGY.md records the rule
- [x] #2 The candle-lighting choice reads 'A fixed number of minutes' / 'מספר דקות קבוע', and the row summary matches
- [x] #3 The holiday Days before stepper shows 'On the eve' / 'בערב החג' at 0; event reminders still show 'On the day'
- [x] #4 Affected Roborazzi baselines re-recorded and reviewed; gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Hebrew strings: settings_israel_diaspora_label → ארץ ישראל / חוץ לארץ; sheet_count_israel/diaspora → ארץ ישראל / חוץ לארץ (day sheet, walkthrough sample card, dayinfo all use these); candle local summary "ישראל %3$d, חו״ל %4$d" → "ארץ ישראל %3$d, חוץ לארץ %4$d"; walkthrough_days_body "לארץ או לחו״ל" → "לארץ ישראל או לחוץ לארץ". Country names (ירושלים, ישראל; ישראל · GMT+2) stay: they name the state, not the halachic distinction.
2. Candle choice: settings_candle_lighting_use_own → "A fixed number of minutes" / "מספר דקות קבוע"; own summary → "Fixed: N min before sunset, everywhere" / "מספר דקות קבוע: N דק׳ לפני השקיעה בכל מקום".
3. New string settings_holiday_on_the_eve ("On the eve" / "בערב החג"); holidayDaysBeforeLabel uses it at 0; event_reminder_on_the_day unchanged.
4. TERMINOLOGY.md rows for 1 and 2 (and the eve label).
5. Update SettingsStepperLabelsTest / SettingsStepperRowTest; add a test that event reminders keep On the day.
6. Gate + verifyRoborazziDebug; re-record failing baselines only and review; artifacts in /tmp/TASK-129/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implemented and verified on the task branch (commit follows this note).

Changes: Hebrew strings settings_israel_diaspora_label, sheet_count_israel/diaspora (used by the day sheet, the walkthrough sample card and dayinfo), the candle local-custom summary (ארץ ישראל / חוץ לארץ, with a no-break space inside ארץ ישראל so it does not wrap mid-phrase), walkthrough_days_body. Country-name uses (ירושלים, ישראל; ישראל · GMT+2) stay: they name the state. No notification, widget or code text used the old words. Candle choice → A fixed number of minutes / מספר דקות קבוע; summary → Fixed: N min… / קבוע: N דק׳…. New string settings_holiday_on_the_eve (On the eve / בערב החג) in holidayDaysBeforeLabel; event_reminder_on_the_day unchanged and now pinned by tests. TERMINOLOGY.md: three table rows plus the ארץ ישראל / חוץ לארץ rule. SettingsHoursBeforeScreenshotTest now seeds holiday notices at 0, so a baseline shows the stepper at 0.

Verification: AGENTS.md gate (assembleDebug, testDebugUnitTest, lintDebug) passes; :app:verifyRoborazziDebug passes after re-recording the 17 baselines whose text changed (8 failed verify; 9 more changed under the diff tolerance), all reviewed. dayinfo 2027-04-23 --lang he: New York "פסח · יום 2 מתוך 8 · חוץ לארץ", Jerusalem "… · יום 2 מתוך 7 · ארץ ישראל". Artifacts: /tmp/TASK-129/ (baselines/, compare/, dayinfo/ renders, gate/verify logs).

Handover: backlog/handover/TASK-129.md (one draft: Figma frames still show the old words; not checked live). Not affected by TASK-124: no ClockTime/formatting changes.

CI run 50903709095 passed on master (7e6ab5b8daec57110c194951213965e14c22b270).
<!-- SECTION:NOTES:END -->
