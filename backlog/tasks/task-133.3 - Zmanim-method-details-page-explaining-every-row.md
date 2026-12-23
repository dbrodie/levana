---
id: TASK-133.3
title: Zmanim method details page explaining every row
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T12:39:16Z'
updated_date: '2026-12-23T15:56:33Z'
field_updated_at:
  content: '2026-12-23T15:07:47.200Z'
  status: '2026-12-23T15:56:33.513Z'
  assignee: '2026-12-23T15:56:33.513Z'
labels:
  - zmanim
  - halacha
  - store-listing
dependencies:
  - TASK-133.1
parent_task_id: TASK-133
priority: medium
type: feature
ordinal: 153000
workflow_history:
  - at: '2026-12-23T12:39:16Z'
    status: To Do
  - at: '2026-12-23T15:56:33Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
A details page the user can open that explains, for each zmanim method (parent task), every row it shows: what the time is for (halachically, in one or two plain sentences) and how this method computes it (the rule in words, e.g. "72 minutes before sunrise", "when the sun is 16.1° below the horizon", "from the city's height in Jerusalem"), including the second lines (GRA, Rabbeinu Tam, stringent, לכתחילה/בדיעבד) and the fast and Shabbat-end rows.

- English and Hebrew, following specs/TERMINOLOGY.md and LANGUAGE_RULES.md.
- Opens from the zmanim method chooser (subtask 2) and from the Zmanim screen.
- The wording of each rule must agree with the engine's table (subtask 1); one source of truth for both is preferred.
- The explanations draw on the research reports listed in subtask 1 (they give the halachic basis of each time); no source names in the UI unless the coordinator decides otherwise — bring the question.
- Roborazzi renders for each method in English and Hebrew.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 For each method, every row it shows has a plain explanation of what the time is for and how this method computes it, in English and Hebrew
- [ ] #2 The page opens from the method chooser and the Zmanim screen
- [ ] #3 The rule wording agrees with the engine's table
- [ ] #4 Build, unit tests, lint and Roborazzi verification pass
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-133.1 (coordinator, 2026-12-23): Sephardi – Rav Ovadia Yosef lists "Misheyakir (lechatchila)" (60z before sunrise) before "Misheyakir (bedieved)" (66z), as Moreshet Maran does, so the earlier time comes second; confirm the order on the details page (or put them in time order). The line labels are being confirmed in TASK-133.2.
<!-- SECTION:NOTES:END -->
