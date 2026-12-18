## Draft: Figma: empty Add event / Add birthday frames show Save enabled
labels: design-review, figma

Found during TASK-115. The app disables the top-bar Save when the form can't be saved. AddEditEventState.canSave needs a non-blank title, and ContactBirthdayState.canSave needs a chosen contact. The production Figma frames for those states still show Save enabled, though the hint under the field says Save needs a title or contact:
- Screens — Light / 05 My events: "Events / Add event — empty" (Editor top bar 212:9085) and "Birthday / Add birthday — no contact yet" (212:9209)
- The matching Dark and Hebrew frames (e.g. Hebrew "Events / Add event — empty (Hebrew UI)", Editor top bar 213:11892), and the date-picker frames opened from an empty event form, if their form is empty

Before TASK-115 the Button set had no Text/Disabled variant. TASK-115 added "Style=Text, State=Disabled" (LTR 221:20849, RTL 221:20852), so the fix is to set the nested Save instance to State=Disabled in those frames. No app change.
