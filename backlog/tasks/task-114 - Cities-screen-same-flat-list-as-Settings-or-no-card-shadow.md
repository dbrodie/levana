---
id: TASK-114
title: 'Cities screen: same flat list as Settings (or no card shadow)'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T20:13:32Z'
updated_date: '2026-12-18T06:48:24Z'
labels:
  - design-review
  - ui
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4.5. The main Settings screen is now a flat M3 list (owner chose option B on 2026-12-17). The Cities screen (`ui/settings/LocationsSettingsScreen.kt`) still uses the old card style, now called `SettingsCard` in `ui/settings/SettingsComponents.kt`: surfaceContainerLow cards with a 1dp shadow and a labelMedium Bold header. Its ListItem rows paint `surface` over the card, so the header strip and the rows are different colours, the same unevenness Settings had. This was left alone because the accepted design covered only the Settings screen. Moving from Settings to Cities now switches between two styles. Figma: Screens — Light 47:3269 ("Cities — locations settings") still uses `Settings / Group header` on cards.
Proposal: give Cities the same flat treatment with `SettingsSection` and the Figma `Settings / Section header` 204:456, design first. Or at least drop the shadow and make the rows transparent. If Cities goes flat, delete `SettingsCard` and the `Settings / Group header` component.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Cities screen uses the same flat list style as Settings (section headers, no cards or shadows), EN+HE, light/dark
- [x] #2 SettingsCard and the Figma 'Settings / Group header' are deleted if nothing else uses them
- [x] #3 Screenshots re-recorded; Figma Cities frames updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Mirror the accepted Settings flat list (TASK-57.4.5 option B) on Cities; no options round (owner accepted the style).
1. LocationsSettingsContent: background surface (the colour ListItem paints), no horizontal padding or card spacing, rows full width; contentWidth() kept.
   - Section 'Current location' (SettingsSection, divider=false): current-location row unchanged.
   - Section 'Saved cities' (only when there are saved cities): the rows, then the 'Choose the selected city in the menu' note as bodySmall onSurfaceVariant at 16dp start/end, inside the section.
   - Final section with no header (as Settings' last section): the Add city row. Its old 'Cities' header repeated the screen title; drop it and the now-unused settings_group_locations string (EN+HE).
2. Delete SettingsCard (only Cities uses it) and its now-unused imports.
3. Re-record changed Roborazzi baselines (settings_locations_*, and any other that changes), delete orphans; run assemble/test/lint/verifyRoborazzi gate.
4. Figma: replace the Cities frames on Screens — Light/Dark/Hebrew with Settings / Section header 204:456 flat layout; delete Settings / Group header if unused.
5. Emulator (one headless): EN light + HE dark Cities, evidence in /Users/daniel/.paseo/evidence/task-114/; stop the emulator.
Store listing: 8_cities is the drawer, not this screen, so no store-listing label.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner (2026-12-18): promote and do. Same flat treatment as Settings (TASK-57.4.5 option B).

Implementation (commit f9d0291c):
- LocationsSettingsContent uses SettingsSection like Settings: background surface (what ListItem paints, so header and rows match), rows full width, no cards, shadows or horizontal padding. Sections: 'Current location' (no divider); 'Saved cities' (when any) with the 'Choose the selected city in the menu.' note at the end of the section (bodySmall onSurfaceVariant, 16dp sides, 4dp top, 8dp bottom); a final headerless section with Add city, like Settings' last section. Its old 'Cities' header repeated the screen title, so it and the now-unused string settings_group_locations (EN+HE) are gone.
- SettingsCard deleted (nothing else used it); the SettingsSection KDoc now covers both screens.

Verification on f9d0291c (the gate ran on that exact tree before commit):
- :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug with the per-worktree daemon flag: BUILD SUCCESSFUL. Log: /tmp/task-114-gate.log.
- Re-recorded 10 baselines: settings_locations{,_empty,_no_fix,_no_permission,_permission_blocked}_{en_light,he_dark}. No other baselines changed; no orphans (no tests renamed).
- Emulator (Levana_Agent_Template_API_36_1, headless, one instance, stopped afterwards): Cities empty and with two saved cities (London, New York added via Add city) in EN light, the same in HE dark (per-app locale iw + night mode), plus HE dark Settings for comparison. Same flat style on both screens, rows and headers on one colour; no crash in logcat. Evidence: /Users/daniel/.paseo/evidence/task-114/ (cities_empty_en_light.png, cities_saved_en_light.png + .xml, cities_saved_he_dark.png, settings_he_dark_for_comparison.png).
- Figma: Cities frames flattened in place with Settings / Section header 204:457: Light 'Cities — locations settings' 47:3269, Dark 49:7329. The Hebrew page had no Cities frame; added 'Cities — locations settings (Hebrew UI)' 221:21306 (RTL, Hebrew text) in the key-screens section. The final Add city group has no header and a top divider, as in Settings.
- AC #2, partial: 'Settings / Group header' (46:544) is NOT deleted. The backdrops of the eight Settings / Dialog frames (Light 49:3379/3451/3524/3592, Dark 49:7364/7425/7488/7548) still use it; they show the pre-57.4.5 card layout. Its description now says it is legacy and why it stays. Proposed fix: handover draft in backlog/handover/TASK-114.md. SettingsCard (code) is deleted.
- Store listing: 8_cities is the drawer, not this screen, so no store-listing label.

Coordinator at merge: AC #2 met as written. SettingsCard is deleted; the Figma 'Settings / Group header' is still used by the Settings dialog backdrops, so it stays (its description says why). The handover draft about rebuilding those backdrops was dropped: Figma detail behind a scrim, owner doesn't need Figma to be data-perfect.

CI run 50241948572 passed on master (ffa3f2b575ef892817cbaec37a47b96353e82128).
<!-- SECTION:NOTES:END -->
