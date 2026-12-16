---
id: TASK-71
title: Rename the 'Yahrzeit rules' label so it can't read as an exclamation
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T08:33:28Z'
updated_date: '2026-12-16T08:58:39Z'
labels:
  - design-review
  - i18n
  - store-listing
dependencies: []
priority: low
ordinal: 112000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-16). In English, the My events row label 'Yahrzeit rules' can be misread as an exclamation ('Yahrzeit rules!'). Rename the user-facing wording for this concept to something unambiguous and plain.

What the setting means: an event marked this way is treated as a yahrzeit, so its date in years where it doesn't exist as-is (Adar in a leap year, 30 Adar I, 30 Cheshvan / 30 Kislev in short years, the first yahrzeit) follows the yahrzeit options in Settings, instead of the simple anniversary matching used for other events. Code identifiers (useYahrzeitRules, YahrzeitRules) stay as they are; this is a wording change only.

Strings in scope (English, values/):
- events_yahrzeit_rules: 'Yahrzeit rules', the My events row label (the problem case)
- event_yahrzeit_rules: 'Use yahrzeit Adar rules', the event editor switch (also inaccurate: it covers 30 Cheshvan/Kislev too, not only Adar)
- event_yahrzeit_rules_description: 'Adar dates follow Settings → Yahrzeit settings. Adar I and II remain separate.'
- settings_group_yahrzeit: 'Yahrzeit settings'
- walkthrough_events_body: '…with the right leap-year and yahrzeit rules…'
Hebrew (values-iw/): כללי יארצייט, החלת כללי יארצייט באדר, הגדרות יארצייט and the description. The Hebrew has no exclamation ambiguity, but should keep the same meaning as the new English, and the switch label shouldn't say Adar only.

Direction: describe what the user is choosing, not 'rules'. For example the switch 'This is a yahrzeit' / 'זהו יארצייט' with a description saying leap-year and missing-day dates follow Settings → Yahrzeits; the row label simply 'Yahrzeit' / 'יארצייט'; the Settings group 'Yahrzeits' / 'יארצייט'. Propose the final wording with one or two alternatives in the task notes, following specs/TERMINOLOGY.md (sentence case, canonical spellings), and add the chosen terms to TERMINOLOGY.md.

Also update: the Figma frames that show these labels (event editor, My events, Settings; text only, per specs/FIGMA.md), affected Roborazzi baselines, and specs/PROJECT_SPEC.md line 36 if its wording should follow. Check whether any store screenshot shows the label (shot 7 shows the event editor); if so add the store-listing label and a 'Store listing:' note, without committing fastlane/.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 No user-facing English or Hebrew text calls this setting 'rules'; the row label, editor switch, its description, the Settings group and the walkthrough use the new wording
- [x] #2 The editor switch describes the whole behaviour (leap-year Adar and missing 30th days), not Adar only
- [x] #3 specs/TERMINOLOGY.md records the chosen terms; Figma frames and affected screenshot baselines are updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Behaviour checked (HebrewDateMatcher.occurrences/yahrzeitOccurrences, SettingsScreen 'Yahrzeit settings' group): with the switch on, a date in Adar of an ordinary year follows the leap-year Adar and first-yahrzeit settings in a leap year; 30 Adar I follows 'Also mark 1 Nisan' in ordinary years; 30 Cheshvan/Kislev follows the missing-day setting; a date recorded in Adar I or Adar II stays in that Adar. Settings 'Yahrzeit settings' is a group header on the main Settings screen (no separate screen). So the editor text must cover leap-year Adar and 30th days a month lacks, not Adar only.

Proposed final wording (EN / HE):
1. events_yahrzeit_rules (My events row): 'Yahrzeit' / 'יארצייט'
2. event_yahrzeit_rules (editor switch): 'This is a yahrzeit' / 'זהו יארצייט'
3. event_yahrzeit_rules_description: 'Leap-year Adar dates and 30th days the month lacks that year follow Settings → Yahrzeits. Adar I and II remain separate.' / 'תאריכי אדר בשנה מעוברת ויום ל׳ שחסר בחודש באותה שנה נקבעים לפי הגדרות ← יארצייט. אדר א׳ ואדר ב׳ נשארים נפרדים.'
4. settings_group_yahrzeit: 'Yahrzeits' / 'יארצייט'
5. walkthrough_events_body: '…return each year on their Hebrew date, with leap years and yahrzeit dates handled the way you choose. …' / '…חוזרים מדי שנה בתאריך העברי, ושנים מעוברות ותאריכי יארצייט מחושבים לפי מה שבוחרים. …'

Alternatives considered:
- Switch 'Mark as yahrzeit' / 'סימון כיארצייט': an action verb on a switch reads like a button; 'This is a yahrzeit' states what the user is choosing, which suits a switch.
- Row label 'Yahrzeit dates' / Settings group 'Yahrzeit dates' ('תאריכי יארצייט'): more explicit, but longer; the row label is a small type tag next to the date, so the bare term is clearest. 'Yahrzeits' for the group matches the other Settings group names (nouns, e.g. Notifications/Appearance) and the TERMINOLOGY term.

Steps: update values/ and values-iw/ strings; YahrzeitRules.kt KDoc path; TERMINOLOGY.md rows; PROJECT_SPEC line 36 ('Explicit yahrzeit rules' → 'Yahrzeit options' wording); Figma text in event editor, My events, Settings frames (EN + HE, light/dark); re-record only changed Roborazzi baselines; build/test/lint/verifyRoborazzi; emulator check EN + HE; store screenshot 7 check.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implemented the proposed wording from the plan (no alternative adopted).

Old → new:
- events_yahrzeit_rules: 'Yahrzeit rules' → 'Yahrzeit'; 'כללי יארצייט' → 'יארצייט'
- event_yahrzeit_rules: 'Use yahrzeit Adar rules' → 'This is a yahrzeit'; 'החלת כללי יארצייט באדר' → 'זהו יארצייט'
- event_yahrzeit_rules_description: 'Adar dates follow Settings → Yahrzeit settings. Adar I and II remain separate.' → 'Leap-year Adar dates and 30th days the month lacks that year follow Settings → Yahrzeits. Adar I and II remain separate.'; HE → 'תאריכי אדר בשנה מעוברת ויום ל׳ שחסר בחודש באותה שנה נקבעים לפי הגדרות ← יארצייט. אדר א׳ ואדר ב׳ נשארים נפרדים.'
- settings_group_yahrzeit: 'Yahrzeit settings' → 'Yahrzeits'; 'הגדרות יארצייט' → 'יארצייט'
- walkthrough_events_body: '…with the right leap-year and yahrzeit rules.' → '…with leap years and yahrzeit dates handled the way you choose.'; HE '…לפי כללי השנה המעוברת והיארצייט.' → '…ושנים מעוברות ותאריכי יארצייט מחושבים לפי מה שבוחרים.'
Also: TERMINOLOGY.md table rows + note; PROJECT_SPEC.md line 36 reworded ('Events marked as a yahrzeit follow configurable yahrzeit options for …'); YahrzeitRules.kt KDoc path. Code identifiers and internal code comments unchanged.

Figma (file E1IFrxKcldXbXnvXy5Nzhd, text only): Components 'My events / List card' variants (20:170, 20:186, 42:462, 42:472); Screens Light 16 nodes and Dark 16 nodes (Add/Edit event frames, date picker frames over the editor, Settings group header in 6 Settings frames each; My events rows inherit from the component); Hebrew (RTL) 6 nodes; Onboarding spec card 53:260 (walkthrough body); task pages TASK-10 (12 nodes) and TASK-57.16 (6 nodes) kept consistent. Editor card screenshot checked: description wraps to 3 lines, no clipping.

Verification, tested commit 9d9f88a:
- `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` BUILD SUCCESSFUL (log: /Users/daniel/.paseo/evidence/task-71/gradle.log).
- Roborazzi: 46 baselines re-recorded, all genuine changes (group header text, or the editor description now 3 lines shifting the reminder/save rows behind dialogs): app_add/edit_event, event_reminder_*, events_sorted_events, foldable_add_event_* / foldable_settings_*, picker_* (hebrew_led, gregorian_led, out_of_range, purim_5787, year_list), settings_appearance(_forced_theme), settings_dialog_israel_mode / candle_offset, settings_main_1_top / 2_middle, walkthrough_personal_events(_granted). Note: a test with several captures stops at its first failed capture, so verify had to be re-run until no further captures differed; only those flagged were recorded.
- Emulator (Levana_Agent_Template_API_36_1, debug build of 9d9f88a): walkthrough events page, editor switch + description, My events row 'Yahrzeit', Settings group 'Yahrzeits' in English; editor 'זהו יארצייט' + description, My events row 'יארצייט', Settings group 'יארצייט' in Hebrew. Screenshots: /Users/daniel/.paseo/evidence/task-71/{walkthrough_events_en,editor_en,my_events_en,settings_en,editor_he,my_events_he,settings_he}.png (Hebrew walkthrough text checked in strings only).

Store listing: screenshot 7 (event date picker over the editor) changes slightly — the switch text is hidden by the dialog, but the longer description shifts the Reminder time row and Save button behind it; the walkthrough 'Remember every date' body text changed. No fastlane files changed.
Limitations: none beyond the Hebrew walkthrough page not opened on the emulator.

2026-12-16 coordinator: merged in 25b01e7; local gate passed; CI on master passed (run 49757616416). Store screenshot 7 shifts slightly; regenerate with owner approval.
<!-- SECTION:NOTES:END -->
