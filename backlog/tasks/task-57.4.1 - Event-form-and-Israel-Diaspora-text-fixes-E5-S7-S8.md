---
id: TASK-57.4.1
title: Event form and Israel/Diaspora text fixes (E5, S7, S8)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:48Z'
updated_date: '2026-12-17T19:31:54Z'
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
- [x] #1 E5: no helper line above Title and no e.g. example in the Title box (EN+HE)
- [x] #2 S7: Auto-detect choice explains itself in the dialog (EN+HE)
- [x] #3 S8: subtitle wording updated consistently with the app's terminology (EN+HE)
- [x] #4 Affected screenshot baselines re-recorded; Figma production frames updated to match
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. E5: AddEditEventScreen drops the event_date_hint line and the Title placeholder; delete event_date_hint and event_title_example (EN+HE). The hint line was the TASK-61 focus target after a slow load; move that FocusRequester to the Hebrew date card (first focus target inside it, the clickable date field) so TalkBack still lands on the form, without opening the keyboard on Title.
2. S7: IsraelModeDialog reuses OptionDialog (the Theme dialog pattern) with a one-line description explaining Auto-detect (Israel when the device time zone is Israel's), EN+HE.
3. S8: subtitle -> 'Affects Yom Tov Sheni and Torah readings' / 'משפיע על יום טוב שני ועל הפרשות' (glossary: Torah readings / פרשות). Remove the stale unused duplicate settings_israel_desc.
4. Re-record affected Roborazzi baselines (event editor, settings, Israel dialog; EN/HE/dark), before/after evidence in /Users/daniel/.paseo/evidence/task-57.4.1/, emulator check.
5. Update Figma production frames (event form, settings row, Israel/Diaspora dialog; Light/Dark/Hebrew).
6. Gate: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit 32141493 (gate ran on the identical working tree before committing).
- E5: helper line and Title placeholder removed; event_date_hint and event_title_example deleted (EN+HE). The TASK-61 post-load focus target moved from the removed line to the Hebrew date field (focusRequester on the card; first focus target is the clickable date field), so Title does not grab focus and open the keyboard.
- S7: IsraelModeDialog now uses OptionDialog (Theme dialog pattern) with a description above the options: 'Auto-detect follows the device's time zone.' / 'זיהוי אוטומטי לפי אזור הזמן במכשיר.' This matches DeviceContext: AUTO is Israel when the device zone has Israel's rules. Kept to one line in both languages; the longer 'Israel when the device time zone is Israel's' wrapped to two.
- S8: 'Affects Yom Tov Sheni and Torah readings' / 'משפיע על יום טוב שני ועל הפרשות' (glossary: Torah readings / פרשות; reviewer's Yom Tov Sheni). The stale unused duplicate settings_israel_desc was removed (EN+HE).
- Gate: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug: BUILD SUCCESSFUL (incl. checkScreenshotBaselines).
- Baselines: 40 re-recorded (event add/edit, reminder states, date pickers over the form, foldable add-event/settings, settings top, Israel and app-language dialogs; EN light + HE dark). Before/after: /Users/daniel/.paseo/evidence/task-57.4.1/{before,after}/.
- Emulator (Levana_Agent_Template_API_36_1, debug build of this tree, English): Add event shows no helper line or example; Settings row reads 'Affects Yom Tov Sheni and Torah readings'; the dialog shows the Auto-detect line. Screenshots in /Users/daniel/.paseo/evidence/task-57.4.1/emulator/. Limitations: Hebrew was checked only in Roborazzi baselines, not on device. The slow-load focus path was not reproduced on device (that needs a debug-only delay, as in TASK-61).
- Figma production frames updated: Light and Dark (5 event-form and date-picker frames each: helper line and its spacer removed; Israel/Diaspora subtitle in 6 settings frames; Israel/Diaspora dialog gets the description text cloned from the Theme dialog). Hebrew: 2 form frames, 1 settings row. No Title-box e.g. example existed in Figma.
- Store listing: none (event form, settings text only).

CI run 50137695148 passed on master (f619e6a6370099d9ba1a40c24ba6564f113382fc).
<!-- SECTION:NOTES:END -->
