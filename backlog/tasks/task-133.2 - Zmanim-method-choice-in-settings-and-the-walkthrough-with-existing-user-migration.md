---
id: TASK-133.2
title: >-
  Zmanim method choice in settings and the walkthrough, with existing-user
  migration
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T12:39:16Z'
updated_date: '2026-12-23T15:56:33Z'
field_updated_at:
  content: '2026-12-23T15:07:46.917Z'
  status: '2026-12-23T15:56:33.257Z'
  assignee: '2026-12-23T15:56:33.257Z'
labels:
  - zmanim
  - settings
  - walkthrough
  - store-listing
dependencies:
  - TASK-133.1
parent_task_id: TASK-133
priority: high
type: feature
ordinal: 152000
workflow_history:
  - at: '2026-12-23T12:39:16Z'
    status: To Do
  - at: '2026-12-23T15:56:33Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Let the user choose the zmanim method (parent task; engine from subtask 1).

- Settings: a "Zmanim method" / "שיטת הזמנים" row showing the current method, opening a chooser with the five methods, each with its one-line description. Add the term and the method names (English and Hebrew) to specs/TERMINOLOGY.md, following its rules (ארץ ישראל / חוץ לארץ etc.).
- Walkthrough: a step where the user chooses the method. It needs a sensible preselection (propose one, e.g. by Israel mode, and bring it to the coordinator as a question).
- Existing users: moved to "Eretz Yisrael – Ashkenaz" (the engine's default) and shown the walkthrough again once after the update, so they can choose. Their other settings are kept.
- A link from the chooser to the details page (subtask 3), if it has landed; otherwise leave a clear hook.
- Roborazzi renders for the settings row, the chooser and the walkthrough step, in English and Hebrew, light and dark.

Out of scope: Custom (its own task).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Settings has a Zmanim method row and chooser with the five methods and their descriptions
- [ ] #2 The walkthrough has a step to choose the method
- [ ] #3 Existing users are moved to Eretz Yisrael – Ashkenaz and shown the walkthrough again once
- [ ] #4 The term and method names are in specs/TERMINOLOGY.md in English and Hebrew
- [ ] #5 Build, unit tests, lint and Roborazzi verification pass
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-133.1 (coordinator, 2026-12-23): (1) Confirm the labels of the methods' new lines against TERMINOLOGY (defined in ZmanimRepository's companion; agent proposals): "Alot hashachar (90 min.)" / "עלות השחר (90 דק׳)" and "(72 min.)" for method 3's 19.75°/16.01°; "Misheyakir (lechatchila/bedieved)"; "Netz hachama (sea level)" / "הנץ החמה (מישורי)"; "Sof zman Shema/tefillah (Baal HaTanya)"; method 2's mincha/plag "(MGA)"/"(GRA)"; "Shkia (from height)" / "שקיעה (מהגובה)"; "Tzeit hakochavim (lechumra)" / "(לחומרא)", "(Rabbeinu Tam)" / "(ר״ת)", "Havdalah (Rabbeinu Tam)", "Fast ends (Rabbeinu Tam)", "Fast ends (lechumra)". Existing users of the default method now see "Alot hashachar (90 min.)" where they selected Alot hashachar. (2) Settings → Halachic times lists ZmanimRepository.selectableZmanim(method), built from a sample day in Jerusalem, so method 3 offers "Shkia (from height)" everywhere though it exists only in Jerusalem; list the lines for the selected city when reworking the settings screen.
<!-- SECTION:NOTES:END -->
