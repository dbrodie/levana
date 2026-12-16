---
id: TASK-71
title: Rename the 'Yahrzeit rules' label so it can't read as an exclamation
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T08:33:28Z'
updated_date: '2026-12-16T08:35:37Z'
labels:
  - design-review
  - i18n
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
- [ ] #1 No user-facing English or Hebrew text calls this setting 'rules'; the row label, editor switch, its description, the Settings group and the walkthrough use the new wording
- [ ] #2 The editor switch describes the whole behaviour (leap-year Adar and missing 30th days), not Adar only
- [ ] #3 specs/TERMINOLOGY.md records the chosen terms; Figma frames and affected screenshot baselines are updated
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
