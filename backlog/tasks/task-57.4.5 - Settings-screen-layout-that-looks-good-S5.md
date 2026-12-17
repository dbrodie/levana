---
id: TASK-57.4.5
title: Settings screen layout that looks good (S5)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:51Z'
updated_date: '2026-12-17T20:25:00Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 119000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 S5 (owner 2026-12-17): the problem is real (elevated group cards with shadows, single-row groups like Halachic times / Developer / About), but don't apply the reviewer's 'flat list' suggestion blindly. Explore a few options in Figma (task page), pick one that looks good and reads well in EN and HE, get owner acceptance, then implement. Also settles the TASK-57.12 card-shadow item.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Two or three options on a Figma task page; owner accepts one
- [x] #2 Settings implemented to the accepted design, EN+HE
- [x] #3 Screenshots re-recorded; Figma production frames updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Phase 1 (design): Figma page 'TASK-57.4.5 — Settings layout' (page 198:24950) with the current design for reference and three options, each in EN/HE x light/dark. All three merge the single-row groups: Halachic times joins the Calendar group (Cities, System calendars, Halachic times), and Developer settings + About become one final group with no header. All three drop the 1dp shadow.
- A (198:25754) Grouped tiles, as in Android 16 / Pixel Settings (M3 Expressive): section header (titleSmall, primary) above the group; each row is its own surfaceContainer tile, 2dp gaps, 20dp outer corners, 4dp inner corners, no dividers.
- B (198:26419) Flat M3 list: full-width rows on the background, titleSmall primary headers, a full-width outlineVariant divider between sections, no dividers inside them.
- C (198:27106) Flat filled cards: the current cards without the shadow, with rows transparent so the card fill is even (today ListItem paints surface over the surfaceContainerLow card), and the same inset dividers.
Screenshots: /Users/daniel/.paseo/evidence/task-57.4.5/design/. Recommendation: A. Then stop for owner acceptance.
Phase 2 (after acceptance): change SettingsGroup/SettingsScreen (and NotificationsSection rows) to the accepted design, re-record the Settings Roborazzi baselines, check on the emulator, move the frames into Screens (Light/Dark/Hebrew) and update the Settings components in Figma.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision 2026-12-17: option B (flat list), accepted via AskUserQuestion and confirmed by the coordinator. This also settles TASK-57.12 item 3 (card shadows): the main Settings screen has no cards, so there is nothing left to un-shadow there. 57.12 itself says to skip item 3 if S5 makes Settings a flat list. The Cities screen still uses the old shadowed card (now `SettingsCard`); see the handover draft.

Implementation (commit 6313c0fb):
- `SettingsSection` (ui/settings/SettingsComponents.kt) is a flat section: a full-width outlineVariant divider (none on the first section), a titleSmall primary header with heading semantics at 16dp start / 20dp top / 4dp bottom, then the rows; 8dp bottom padding. The last section has no header.
- SettingsScreen: background `surface`, the colour ListItem paints, so rows and screen match. No horizontal padding (rows full width), no dividers inside a section. Halachic times moved into Calendar (Cities, System calendars, Halachic times); Developer settings and About share the final, headerless section. Removed the unused strings settings_group_halachic_times/_developer/_about (EN+HE) and `SettingsRowDivider`.
- The old card is renamed `SettingsCard` and used only by LocationsSettingsScreen, which is unchanged (its baselines didn't change).
- SettingsScreenshotTest main: the middle capture now scrolls to the Appearance header, since the Halachic times header is gone.

Verification on 6313c0fb (the gate ran on that exact tree before it was committed):
- `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` with the per-worktree daemon flag: exit 0. Log: /tmp/task-57.4.5-gate.log.
- Re-recorded 32 baselines: settings_main_*, settings_appearance*, settings_dialog_*, settings_notifications_* (EN light / HE dark) and foldable_settings_fold8_* (4). No other baselines changed.
- Emulator (Levana_Agent_Template_API_36_1, headless; stopped afterwards): Settings in EN light (top and bottom) and HE dark matches the Figma option B frames. Screenshots: /Users/daniel/.paseo/evidence/task-57.4.5/emulator/. The emulator showed a System UI ANR dialog on boot; Wait cleared it, and it isn't related to the app.
- Figma: the task page 'TASK-57.4.5 — Settings layout' (198:24950) keeps all options. New component set `Settings / Section header` (204:456; LTR/RTL; titleSmall, 20/4 padding) on Components. `Settings / Group header` description now says it is the Cities card header. Production frames replaced with option B: Light 'Settings — full scroll' 204:12570 and 'Settings — top (viewport)' 204:12607; Dark 204:20975 and 204:21012; Hebrew 'Settings — top (Hebrew UI)' 204:24954.
- Store listing: no store screenshot shows Settings (8_cities is the drawer), so no store-listing label.

CI run 50148207806 passed on master (b8c24dfdb30247108dbee441add9f402e99f38db).
<!-- SECTION:NOTES:END -->
