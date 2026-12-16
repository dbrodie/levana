---
id: TASK-72
title: Walkthrough permission text uses the singular 'you' in Hebrew
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T09:38:29Z'
updated_date: '2026-12-16T10:24:05Z'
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
- [x] #1 Every Hebrew walkthrough string addresses the user in the plural (שלכם etc.), consistent with the in-app prompts; no other wording changes
- [x] #2 Affected Hebrew walkthrough screenshot baselines and the Onboarding Hebrew Figma text are updated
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit: 8b14b0f (strings + baselines; this notes commit follows).

Changes: the 11 Hebrew strings in the plan, values-iw/walkthrough_strings.xml only. Every line of the file was checked; the rest are impersonal (בוחרים, פותחים…), labels, sample data, or first person (walkthrough_allow_location 'שימוש במיקום שלי', kept). English untouched; no code changes.

Build: ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug — BUILD SUCCESSFUL (log: /Users/daniel/.paseo/evidence/task-72/gradle.log).

Baselines re-recorded (recordRoborazziDebug changed only these 12, all Hebrew walkthrough): walkthrough_{welcome_hebrew_calendar,zmanim_location,zmanim_location_granted,agenda,agenda_update,reminders,reminders_granted,device_calendars,device_calendars_granted,appearance,run_3_first,run_3_last}_he_dark.

Figma (E1IFrxKcldXbXnvXy5Nzhd): nothing to update. The Onboarding page has no Hebrew walkthrough frames (only the English reference pages and the spec cards; its Hebrew text is sample dates and zman names), and a search of 'Screens — Hebrew (RTL)' for שלך/לך/לפניך/בחרת found only the parasha name 'לך לך'. Hebrew text was therefore checked in the baselines and on the emulator only.

Emulator (Levana_Agent_Template_API_36_1, debug build of 8b14b0f, app locale he): stepped through all 9 walkthrough pages; every title, body and permission prompt shows the plural wording (UI XML text confirmed). Evidence: /Users/daniel/.paseo/evidence/task-72/he_page_01..09.{png,xml} (he_01.png is just a system 'Digital Wellbeing isn't responding' dialog at first boot, unrelated).

Store listing: Hebrew walkthrough text only; store copy is English, so no store-listing impact.

2026-12-16 coordinator: merged in ac0b159; local gate passed; CI on master passed (run 49773092472).
<!-- SECTION:NOTES:END -->
