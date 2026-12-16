---
id: TASK-57.18
title: Align the in-app permission prompts with the walkthrough's wording
status: Done
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T09:50:02Z'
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
- [x] #1 The four in-app permission prompts say what access is used for and that nothing leaves the device, consistent with the walkthrough, in English and Hebrew (plural you)
- [x] #2 Existing Figma frames' text and affected screenshot baselines are updated; no new design
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Wording only; no code, layout or permanently-denied handling (TASK-57.29) changes. Reuse the walkthrough's phrases ("only reads … never changes", "on the contact itself, in a field of its own", "Nothing leaves your device"). Hebrew uses plural you (שלכם) like TASK-57.29's strings.

1. calendar_selection_permission_title (System calendars; Agenda > Choose calendars)
   - EN: "Bring in your plans" → "Show your calendar events". HE: "הוספת התוכניות שלך" → "הצגת האירועים מהיומנים שלכם".
   - Why: plain title naming what the access gives, instead of a slogan; HE singular → plural.
2. calendar_selection_permission_description
   - EN: "Levana needs permission to read your calendars to display your events on the Hebrew calendar." → "Levana only reads your calendars to show their events alongside Hebrew dates. It never changes them, and nothing leaves your device."
   - HE: "לבנה צריכה הרשאה לקרוא את היומנים שלך כדי להציג את האירועים שלך בלוח השנה העברי." → "לבנה רק קוראת את היומנים שלכם כדי להציג את האירועים לצד התאריכים העבריים. היא אף פעם לא משנה אותם, ושום דבר לא יוצא מהמכשיר."
   - Why: says what access is used for, read-only, and nothing leaves the device (walkthrough_permission_calendar).
3. events_contacts_permission_title (My events > Birthdays; Add birthday card)
   - EN: "Contacts permission required" → "Hebrew birthdays on your contacts". HE: "נדרשת הרשאת גישה לאנשי הקשר" → "ימי הולדת עבריים באנשי הקשר שלכם".
   - Why: names the purpose rather than the requirement; works as title for both screens.
4. events_contacts_permission_description
   - EN: "Grant permission to manage Hebrew birthdays on your contacts" → "Levana saves each Hebrew birthday on the contact itself, in a field of its own. Nothing leaves your device."
   - HE: "יש לאשר הרשאה כדי לנהל ימי הולדת עבריים באנשי הקשר שלך" → "לבנה שומרת כל יום הולדת עברי באיש הקשר עצמו, בשדה משלו. שום דבר לא יוצא מהמכשיר."
   - Why: same explanation as walkthrough_permission_contacts; the button already says Grant permission.
5. birthday_contacts_permission_description (Add birthday, TASK-57.32)
   - EN: "Levana needs access to your contacts to check and save this Hebrew birthday." → "Levana needs your contacts to check and save this Hebrew birthday. It's saved on the contact itself, in a field of its own. Nothing leaves your device."
   - HE: "לבנה צריכה גישה לאנשי הקשר כדי לבדוק ולשמור את יום ההולדת העברי הזה." → "לבנה צריכה גישה לאנשי הקשר שלכם כדי לבדוק ולשמור את יום ההולדת העברי הזה. הוא נשמר באיש הקשר עצמו, בשדה משלו. שום דבר לא יוצא מהמכשיר."
   - Why: keeps the specific purpose, adds where it is stored and the reassurance.
6. agenda_calendar_permission: unchanged ("See your phone's calendar events here too" / "אפשר להציג כאן גם את אירועי היומן בטלפון"). It is a short invitation banner that leads to the Choose calendars screen, which now carries the explanation; it has no singular-you Hebrew.

Then: update text in the Figma frames that show these prompts (text only); re-record only the Roborazzi baselines whose text changes; build/test/lint/verifyRoborazzi; emulator check EN + HE of System calendars, Agenda calendars, My events > Birthdays and Add birthday without permission; evidence in /Users/daniel/.paseo/evidence/task-57.18/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit: 0b745da (string changes + baselines; this notes/handover commit follows).

Changes: calendar_selection_permission_title/_description, events_contacts_permission_title/_description and birthday_contacts_permission_description in values and values-iw (localized_ui_strings.xml), as in the plan. agenda_calendar_permission left unchanged (short invitation that leads to the Choose calendars prompt; Hebrew has no singular you). No code changes; permanently-denied handling untouched.

Build: `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` — BUILD SUCCESSFUL.

Baselines re-recorded (only these 12 changed after recordRoborazziDebug): app_contact_birthday_permission{,_blocked}_{en_light,he_dark}, app_events_birthdays{,_permission_blocked}_{en_light,he_dark}, settings_system_calendars{,_permission_blocked}_{en_light,he_dark}.

Figma (file E1IFrxKcldXbXnvXy5Nzhd), text only: Screens — Light "My events / Birthdays — contacts permission" (23:832, 23:834) and "System calendars / Permission request" (29:2541, 29:2543); Screens — Dark equivalents (37:527, 37:529, 37:1182, 37:1184). No Hebrew frame and no Add birthday permission frame exist for these prompts; the Agenda banner frames keep their unchanged text.

Emulator (Levana_Agent_Template_API_36_1, debug build of 0b745da), English and Hebrew: Settings > System calendars prompt, Agenda banner > Choose calendars prompt, My events > Birthdays without permission, Add birthday without permission (reached by granting contacts, opening the contact picker, revoking, then picking the contact so the screen is restored without permission). All show the new wording; Hebrew uses שלכם. Evidence (PNG + UI XML): /Users/daniel/.paseo/evidence/task-57.18/{en,he}_{settings_system_calendars,agenda_banner,agenda_choose_calendars,my_events_birthdays,add_birthday}.png.

Limitations: Figma has no Hebrew frames for these prompts, so the Hebrew text was checked on the emulator and in the Hebrew baselines only.

Handover: backlog/handover/TASK-57.18.md proposes two drafts (walkthrough Hebrew still uses singular שלך; prompt bodies are start-aligned under centred titles).

2026-12-16 coordinator: handover drafts filed as DRAFT-19 DRAFT-20 .

2026-12-16 coordinator: merged in 7a53a73; local gate passed; CI on master first failed on a Maven Central 429 while Robolectric downloaded android-all (DRAFT-19 filed), re-run passed (run 49766446553).
<!-- SECTION:NOTES:END -->
