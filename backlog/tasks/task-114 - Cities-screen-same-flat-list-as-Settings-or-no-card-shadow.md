---
id: TASK-114
title: 'Cities screen: same flat list as Settings (or no card shadow)'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T20:13:32Z'
updated_date: '2026-12-18T06:27:34Z'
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner (2026-12-18): promote and do. Same flat treatment as Settings (TASK-57.4.5 option B).
<!-- SECTION:NOTES:END -->
