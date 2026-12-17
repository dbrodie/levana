---
id: TASK-57.4.1
title: Event form and Israel/Diaspora text fixes (E5, S7, S8)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:48Z'
updated_date: '2026-12-17T15:26:05Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 115000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 (owner 2026-12-17).
- E5: remove the helper line 'Choose the Hebrew date for this event.' above Title in the add/edit event form, and remove the 'e.g., …' example in the Title box (event_title_example, EN+HE).
- S7: the Israel/Diaspora dialog's Auto-detect choice gets a one-line explanation, like the Theme dialog has (e.g. 'Israel when the device time zone is Israel's').
- S8: tidy the row subtitle 'Affects second day Yom Tov and Torah readings' — check wording against TERMINOLOGY.md / existing terms (reviewer suggested 'Yom Tov Sheni'); keep it short and in both languages.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 E5: no helper line above Title and no e.g. example in the Title box (EN+HE)
- [ ] #2 S7: Auto-detect choice explains itself in the dialog (EN+HE)
- [ ] #3 S8: subtitle wording updated consistently with the app's terminology (EN+HE)
- [ ] #4 Affected screenshot baselines re-recorded; Figma production frames updated to match
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. E5: AddEditEventScreen drops the event_date_hint line and the Title placeholder; delete event_date_hint and event_title_example (EN+HE). The hint line was the TASK-61 focus target after a slow load; move that FocusRequester to the Hebrew date card (first focus target inside it, the clickable date field) so TalkBack still lands on the form, without opening the keyboard on Title.
2. S7: IsraelModeDialog reuses OptionDialog (the Theme dialog pattern) with a one-line description explaining Auto-detect (Israel when the device time zone is Israel's), EN+HE.
3. S8: subtitle -> 'Affects Yom Tov Sheni and Torah readings' / 'משפיע על יום טוב שני ועל הפרשות' (glossary: Torah readings / פרשות). Remove the stale unused duplicate settings_israel_desc.
4. Re-record affected Roborazzi baselines (event editor, settings, Israel dialog; EN/HE/dark), before/after evidence in /Users/daniel/.paseo/evidence/task-57.4.1/, emulator check.
5. Update Figma production frames (event form, settings row, Israel/Diaspora dialog; Light/Dark/Hebrew).
6. Gate: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug.
<!-- SECTION:PLAN:END -->
