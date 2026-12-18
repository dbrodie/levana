---
id: TASK-114
title: 'Cities screen: same flat list as Settings (or no card shadow)'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T20:13:32Z'
updated_date: '2026-12-18T06:28:19Z'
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
- [ ] #1 Cities screen uses the same flat list style as Settings (section headers, no cards or shadows), EN+HE, light/dark
- [ ] #2 SettingsCard and the Figma 'Settings / Group header' are deleted if nothing else uses them
- [ ] #3 Screenshots re-recorded; Figma Cities frames updated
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
<!-- SECTION:NOTES:END -->
