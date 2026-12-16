---
id: TASK-57.18
title: Align the in-app permission prompts with the walkthrough's wording
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T09:23:14Z'
labels:
  - design-review
dependencies: []
references:
  - specs/reviews/2026-11-01-figma-design-review.md
parent_task_id: TASK-57
priority: low
type: chore
ordinal: 88000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Coordinator review (2026-12-16), owner asked for the simplest version. Originally a spike on permission wording (L3) and a permanently-denied variant (L4).

Already done elsewhere, so out of scope here:
- L4, permanently denied: TASK-57.29 added 'Open settings' with an explanation to every permission control (system calendars, Agenda, Birthdays, Cities, notification switches, walkthrough); TASK-57.32 added it to the Add birthday screen; TASK-57.30 adds the notifications-off notice. No new design is needed.
- L3 casing: the button already reads 'Grant permission'.

What's left: the in-app permission prompts explain less, and less reassuringly, than the walkthrough, which already says what access is used for and that nothing leaves the device. Make the prompts say the same thing, reusing the walkthrough's wording:
- calendar_selection_permission_title / _description (System calendars and the Agenda's 'Choose calendars'): today 'Bring in your plans' / 'Levana needs permission to read your calendars to display your events on the Hebrew calendar.' Direction: keep a plain title, and a body in the spirit of walkthrough_permission_calendar ('Levana only reads your calendars and never changes them. Nothing leaves your device.').
- events_contacts_permission_title / _description (My events > Birthdays): today 'Contacts permission required' / 'Grant permission to manage Hebrew birthdays on your contacts'. Direction: in the spirit of walkthrough_permission_contacts ('Hebrew birthdays are saved on the contact itself, in a field of their own. Nothing leaves your device.').
- birthday_contacts_permission_description (Add birthday, from TASK-57.32): align with the above.
- agenda_calendar_permission ('See your phone's calendar events here too'): check it reads consistently; change only if needed.
Hebrew: rewrite the same strings consistently, using the plural 'you' as the walkthrough and TASK-57.29's strings do (today some prompts use the singular 'שלך'). Follow specs/TERMINOLOGY.md.

No Figma page: update the text in existing Figma frames that show these prompts (text only), as TASK-71 did. Re-record only the screenshot baselines whose text changes. A quick emulator check in English and Hebrew of the four prompts is enough.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The four in-app permission prompts say what access is used for and that nothing leaves the device, consistent with the walkthrough, in English and Hebrew (plural you)
- [ ] #2 Existing Figma frames' text and affected screenshot baselines are updated; no new design
<!-- AC:END -->
