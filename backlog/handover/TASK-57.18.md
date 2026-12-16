## Draft: Walkthrough permission text uses the singular 'you' in Hebrew
labels: i18n, walkthrough, design-review

Found during TASK-57.18. The in-app permission prompts now use the plural 'you' (שלכם) in Hebrew, like TASK-57.29's strings, but two walkthrough strings still use the singular:
- walkthrough_permission_calendar: "לבנה רק קוראת את היומנים שלך ואף פעם לא משנה אותם…"
- walkthrough_permission_location: "…בלעדיו היא משתמשת בעיר באזור הזמן שלך."
(app/src/main/res/values-iw/walkthrough_strings.xml lines 37 and 46.) TASK-57.18 left them alone because the walkthrough was out of scope.

Proposal: change שלך → שלכם in both, re-record the affected walkthrough Hebrew baselines and update the Onboarding Hebrew frames' text. walkthrough_strings.xml has 8 lines with שלך in total (no other values-iw file has any), so the fix is really a sweep of the walkthrough's Hebrew to the plural.

## Draft: System calendars and Birthdays permission prompts left-align the body under a centred title
labels: ui, design-review

Found during TASK-57.18 (pre-existing, not changed there). In PermissionRequest (CalendarSelectionScreen.kt) and the My events > Birthdays prompt (EventsScreen.kt) the column centres the title and button horizontally, but the multi-line body Text has no textAlign, so it reads start-aligned under a centred title. TASK-57.18's longer, three-line bodies make it more visible. Evidence: /Users/daniel/.paseo/evidence/task-57.18/en_settings_system_calendars.png, he_my_events_birthdays.png; baselines settings_system_calendars_*.png, app_events_birthdays_*.png. Figma frames 29:2524 and 23:794 show the same.

Proposal: decide in Figma whether the body should be centred (TextAlign.Center) and apply it to both prompts.
