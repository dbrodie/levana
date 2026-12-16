---
id: TASK-71
title: Rename the 'Yahrzeit rules' label so it can't read as an exclamation
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T08:33:28Z'
updated_date: '2026-12-16T08:34:31Z'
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
