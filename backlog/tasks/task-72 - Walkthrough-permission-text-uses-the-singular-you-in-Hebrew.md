---
id: TASK-72
title: Walkthrough permission text uses the singular 'you' in Hebrew
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T09:38:29Z'
updated_date: '2026-12-16T09:55:21Z'
labels:
  - i18n
  - walkthrough
  - design-review
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.18. The in-app permission prompts now use the plural 'you' (שלכם) in Hebrew, like TASK-57.29's strings, but two walkthrough strings still use the singular:
- walkthrough_permission_calendar: "לבנה רק קוראת את היומנים שלך ואף פעם לא משנה אותם…"
- walkthrough_permission_location: "…בלעדיו היא משתמשת בעיר באזור הזמן שלך."
(app/src/main/res/values-iw/walkthrough_strings.xml lines 37 and 46.) TASK-57.18 left them alone because the walkthrough was out of scope.

Proposal: change שלך → שלכם in both, re-record the affected walkthrough Hebrew baselines and update the Onboarding Hebrew frames' text. walkthrough_strings.xml has 8 lines with שלך in total (no other values-iw file has any), so the fix is really a sweep of the walkthrough's Hebrew to the plural.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Every Hebrew walkthrough string addresses the user in the plural (שלכם etc.), consistent with the in-app prompts; no other wording changes
- [ ] #2 Affected Hebrew walkthrough screenshot baselines and the Onboarding Hebrew Figma text are updated
<!-- AC:END -->
