---
id: TASK-57.4.1
title: Event form and Israel/Diaspora text fixes (E5, S7, S8)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:48Z'
updated_date: '2026-12-17T15:23:47Z'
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
