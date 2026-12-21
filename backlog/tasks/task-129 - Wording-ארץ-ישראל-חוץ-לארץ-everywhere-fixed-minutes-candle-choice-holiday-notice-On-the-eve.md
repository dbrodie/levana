---
id: TASK-129
title: >-
  Wording: ארץ ישראל / חוץ לארץ everywhere, fixed-minutes candle choice, holiday
  notice 'On the eve'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T21:13:16Z'
updated_date: '2026-12-21T21:13:21Z'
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
- [ ] #1 Hebrew uses ארץ ישראל / חוץ לארץ in Settings, the walkthrough and the day sheet count; TERMINOLOGY.md records the rule
- [ ] #2 The candle-lighting choice reads 'A fixed number of minutes' / 'מספר דקות קבוע', and the row summary matches
- [ ] #3 The holiday Days before stepper shows 'On the eve' / 'בערב החג' at 0; event reminders still show 'On the day'
- [ ] #4 Affected Roborazzi baselines re-recorded and reviewed; gate passes
<!-- AC:END -->
