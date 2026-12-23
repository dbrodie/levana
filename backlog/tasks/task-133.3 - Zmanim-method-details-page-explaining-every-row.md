---
id: TASK-133.3
title: Zmanim method details page explaining every row
status: To Do
assignee: []
created_date: '2026-12-23T12:39:16Z'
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
