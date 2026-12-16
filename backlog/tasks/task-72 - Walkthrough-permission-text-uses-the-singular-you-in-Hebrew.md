---
id: TASK-72
title: Walkthrough permission text uses the singular 'you' in Hebrew
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T09:38:29Z'
updated_date: '2026-12-16T09:55:54Z'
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

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Wording only, Hebrew only (values-iw/walkthrough_strings.xml); English, layout and code untouched. Every line of the file checked: the 11 strings below address the user in the singular (שלך, לך, לפניך, the verb בחרת); all others are impersonal (בוחרים, פותחים…), labels, first-person (שימוש במיקום שלי, kept) or sample data.

1. walkthrough_welcome_title: הלוח העברי שלך → הלוח העברי שלכם
2. walkthrough_location_title: זמנים לפי המקום שלך → זמנים לפי המקום שלכם
3. walkthrough_location_body: לפי המיקום שלך, או לפי הערים שחשובות לך. … → לפי המיקום שלכם, או לפי הערים שחשובות לכם. …
4. walkthrough_agenda_title: כל מה שלפניך, ברשימה אחת → כל מה שלפניכם, ברשימה אחת
5. walkthrough_agenda_body: …יארצייט והאירועים שלך, יום אחר יום… → …יארצייט והאירועים שלכם, יום אחר יום…
6. walkthrough_reminders_body: …לאירועים שלך ולספירת העומר. → …לאירועים שלכם ולספירת העומר.
7. walkthrough_calendars_title: כל היומנים שלך יחד → כל היומנים שלכם יחד
8. walkthrough_calendars_body: היומנים שבחרת בטלפון… → היומנים שבחרתם בטלפון…
9. walkthrough_appearance_title: בדיוק כמו שנוח לך → בדיוק כמו שנוח לכם
10. walkthrough_permission_location: …בעיר באזור הזמן שלך. → …בעיר באזור הזמן שלכם.
11. walkthrough_permission_calendar: לבנה רק קוראת את היומנים שלך… → לבנה רק קוראת את היומנים שלכם…

Then: re-record only the Hebrew walkthrough Roborazzi baselines whose text changes; update the Onboarding page's Hebrew frames' text in Figma (text only); build/test/lint/verifyRoborazzi; emulator pass through the Hebrew walkthrough, evidence in /Users/daniel/.paseo/evidence/task-72/.
<!-- SECTION:PLAN:END -->
