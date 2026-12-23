---
id: TASK-57.38
title: 'Settings: drop row icons that don''t help'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-18T08:00:02Z'
updated_date: '2026-12-23T14:42:05Z'
field_updated_at:
  status: '2026-12-23T14:42:05.850Z'
  assignee: '2026-12-23T14:42:05.850Z'
  content: '2026-12-23T14:42:05.850Z'
labels:
  - design-review
  - ui
dependencies:
  - TASK-57.37
parent_task_id: TASK-57
ordinal: 132000
workflow_history:
  - at: '2026-12-23T14:42:05Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner (2026-12-18), while choosing icons for TASK-57.37: "Do we need icons for the settings? Why not have a separate task to remove unneeded icons from the settings."

Today almost every Settings row has a leading icon, and several are generic or repeated (for example the four yahrzeit rows all show the sunset icon). Material 3 lists treat leading icons as optional. Android's own Settings puts icons on top-level entries and usually none on rows inside a section.

Design first, on a Figma task page:
- show the current Settings and 2–3 options, for example: no row icons; icons only on rows that open another screen; icons only on section headers;
- the owner picks;
- implement through the TASK-57.37 icon map, removing map entries that are no longer used;
- apply the same choice to the sub-screens that use the Settings list style (Cities, Notifications, Developer, About) if it fits.

Runs after TASK-57.37, which touches the same code.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Owner picked a Settings icon approach on a Figma task page
- [ ] #2 Settings and its sub-screens follow it, in English and Hebrew, light and dark; unused icon-map entries removed
- [ ] #3 Baselines re-recorded; full gate passes; Figma updated
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-57.37 (merged):
Owner question raised during TASK-57.37 (2026-12-18): do the Settings rows need leading icons at all? TASK-57.37 left the Settings icons as they were except where its consistency rules applied (Halachic times = clock, candle-lighting offset and the candle-lighting notification = candle, holiday notification = Celebration, personal-events notification = Event). Open points for this decision:
- The four yahrzeit rows still share the sunset icon (`LevanaIcons.Yahrzeit` = `Outlined.WbTwilight`, also the walkthrough's sample yahrzeit card), by owner decision pending this task.
- "Developer settings" uses a person glyph (`LevanaIcons.DeveloperSettings` = `Outlined.Person`), which reads like the contact icon; a code/build glyph (e.g. `Outlined.Code`, `Outlined.DeveloperMode`) would fit better if rows keep icons.
- "Theme" uses `Outlined.DarkMode`, the same glyph as the day sheet's Tonight card (`LevanaIcons.Tonight`).
Every icon is now a single entry in `ui/icons/LevanaIcons.kt`, so whatever is decided is one edit there plus the Figma `Settings / List item` instances (Light, Dark, Hebrew). Evidence: `/Users/daniel/.paseo/evidence/task-57.37/emulator/en_settings_combined.png`, `he_11_settings_notifications.png`.

Coordinator (2026-12-23): Figma is being retired (TASK-136). Instead of a Figma page, show the current Settings and 2-3 options as renders (Roborazzi or scripts/dayinfo --render; English and Hebrew, light and dark) for the owner to pick from; then implement the pick. AC #1 and #3's Figma parts are replaced by: owner picked from the renders; checked against specs/DESIGN.md once TASK-136 lands.
<!-- SECTION:NOTES:END -->
