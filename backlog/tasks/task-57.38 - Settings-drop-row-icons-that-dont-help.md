---
id: TASK-57.38
title: 'Settings: drop row icons that don''t help'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-18T08:00:02Z'
updated_date: '2026-12-23T15:17:46Z'
field_updated_at:
  status: '2026-12-23T15:17:46.824Z'
  assignee: '2026-12-23T14:42:05.850Z'
  labels: '2026-12-23T15:07:41.086Z'
  content: '2026-12-23T15:17:46.824Z'
labels:
  - design-review
  - ui
  - store-listing
dependencies:
  - TASK-57.37
parent_task_id: TASK-57
ordinal: 132000
workflow_history:
  - at: '2026-12-23T14:42:05Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T15:07:41Z'
    checked: {ac: [1, 2, 3]}
  - at: '2026-12-23T15:17:46Z'
    from: In Progress
    status: Done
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
- [x] #1 Owner picked a Settings icon approach on a Figma task page
- [x] #2 Settings and its sub-screens follow it, in English and Hebrew, light and dark; unused icon-map entries removed
- [x] #3 Baselines re-recorded; full gate passes; Figma updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Owner picked option A (2026-12-23): no leading icons on Settings rows or on its sub-screens (Notifications section, Developer, About, Cities); Cities keeps its device-location status icon (shows state) and the Add city plus.
1. Remove the leading icons in SettingsScreen, NotificationsSection, DeveloperSettingsScreen, AboutScreen and the saved-city pin in LocationsSettingsScreen; drop SettingsSwitchRow's leadingContent parameter.
2. The notification sub-rows keep their indent, as a named SettingsSubRowIndent in SettingsComponents instead of a spacer sized to the old icon column.
3. Remove LevanaIcons entries nothing uses any more (keep Yahrzeit if the walkthrough uses it).
4. Re-record Settings baselines, delete orphans; full gate + :app:verifyRoborazziDebug.
5. After TASK-136 lands on master: merge master, update specs/DESIGN.md's icon map and Settings rule.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-57.37 (merged):
Owner question raised during TASK-57.37 (2026-12-18): do the Settings rows need leading icons at all? TASK-57.37 left the Settings icons as they were except where its consistency rules applied (Halachic times = clock, candle-lighting offset and the candle-lighting notification = candle, holiday notification = Celebration, personal-events notification = Event). Open points for this decision:
- The four yahrzeit rows still share the sunset icon (`LevanaIcons.Yahrzeit` = `Outlined.WbTwilight`, also the walkthrough's sample yahrzeit card), by owner decision pending this task.
- "Developer settings" uses a person glyph (`LevanaIcons.DeveloperSettings` = `Outlined.Person`), which reads like the contact icon; a code/build glyph (e.g. `Outlined.Code`, `Outlined.DeveloperMode`) would fit better if rows keep icons.
- "Theme" uses `Outlined.DarkMode`, the same glyph as the day sheet's Tonight card (`LevanaIcons.Tonight`).
Every icon is now a single entry in `ui/icons/LevanaIcons.kt`, so whatever is decided is one edit there plus the Figma `Settings / List item` instances (Light, Dark, Hebrew). Evidence: `/Users/daniel/.paseo/evidence/task-57.37/emulator/en_settings_combined.png`, `he_11_settings_notifications.png`.

Coordinator (2026-12-23): Figma is being retired (TASK-136). Instead of a Figma page, show the current Settings and 2-3 options as renders (Roborazzi or scripts/dayinfo --render; English and Hebrew, light and dark) for the owner to pick from; then implement the pick. AC #1 and #3's Figma parts are replaced by: owner picked from the renders; checked against specs/DESIGN.md once TASK-136 lands.

Design step (2026-12-23, renders instead of Figma): current Settings, Cities, Notifications, Developer and About, plus three options, rendered with Roborazzi (SettingsScreenshotTest main/developer/about/locations, all four variants EN/HE x light/dark) from a throwaway source transform that was reverted (tools in /tmp/task-57.38/tools/; branch source unchanged). Files: /tmp/task-57.38/{current,optionA,optionB,optionC}_<screen>_<variant>.png and side-by-side sheets /tmp/task-57.38/compare/<screen>_<variant>.png. A = no row icons (Cities keeps its device-location status icon, which shows state, and the Add city plus). B = icons only on rows that open another screen (Cities, System calendars, Halachic times, Developer settings, About); sub-screens as A. C = an icon beside each section header, no row icons. Recommendation: A. Waiting for the owner's pick.

Owner picked option A (relayed by the coordinator, 2026-12-23): no row icons; Cities keeps the device-location status icon and the Add city plus.

Implemented (cec3afc0, merged with master incl. TASK-136 in c9f64e3d; DESIGN.md in the next commit):
- Leading icons removed from Settings, its Notifications section, Developer settings, About, and the saved-city rows in Cities. Cities keeps the device-location status icon and Add city's plus.
- Notification sub-rows (notify mode, notification time, days before, Omer's nightfall/morning/time) keep their indent through SettingsSubRowIndent (SettingsComponents.kt), the same 16dp spacer as before, now named; SettingsSwitchRow's leadingContent is optional and used only for it.
- LevanaIcons: removed PersonalEvents, Location, HalachicTimes, IsraelDiaspora, ModernIsraeliHolidays, HolidayNotifications, FastNotifications, OmerNotifications, Language, Theme, DynamicColor, HolidayTheming, About, CheckForUpdates, Walkthrough, Privacy, Licenses, CityData, DateOverride, ResetWalkthrough, TestCrash, DeveloperSettings and their unused imports. Yahrzeit stays (walkthrough sample yahrzeit). The TASK-57.37 open points (shared yahrzeit glyph, person glyph for Developer, Theme = Tonight glyph) are gone with the rows' icons.
- specs/DESIGN.md: Lists rule no longer says rows have a leading icon; new 'No row icons in Settings' rule; icon-map rows for the removed Settings entries removed or reworded.

Verification on c9f64e3d (merge with master): assembleDebug, testDebugUnitTest (1407 tests, 0 failures, 9 skipped), lintDebug and verifyRoborazziDebug all pass. 46 Settings baselines re-recorded (settings_*, foldable_settings_*); no other baseline changed, no orphans. Renders of the final screens in all four variants (EN/HE x light/dark): /Users/daniel/.paseo/evidence/task-57.38/final/; design renders and comparison sheets: /Users/daniel/.paseo/evidence/task-57.38/ (copied from /tmp/task-57.38/). No emulator: Robolectric renders cover a static row-layout change.

Store listing: the Cities store screenshot (fastlane .../phoneScreenshots/8_cities.png) shows saved-city pins that are now gone; refresh at release.

CI run 51365099667 passed on master (3741ea18caca314a3ef6e3f0b776b72a0ea89766).
<!-- SECTION:NOTES:END -->
