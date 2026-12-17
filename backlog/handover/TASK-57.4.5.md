## Draft: Cities screen: same flat list as Settings (or no card shadow)
labels: design-review, ui

From TASK-57.4.5. The main Settings screen is now a flat M3 list (owner chose option B on 2026-12-17). The Cities screen (`ui/settings/LocationsSettingsScreen.kt`) still uses the old card style, now called `SettingsCard` in `ui/settings/SettingsComponents.kt`: surfaceContainerLow cards with a 1dp shadow and a labelMedium Bold header. Its ListItem rows paint `surface` over the card, so the header strip and the rows are different colours, the same unevenness Settings had. This was left alone because the accepted design covered only the Settings screen. Moving from Settings to Cities now switches between two styles. Figma: Screens — Light 47:3269 ("Cities — locations settings") still uses `Settings / Group header` on cards.
Proposal: give Cities the same flat treatment with `SettingsSection` and the Figma `Settings / Section header` 204:456, design first. Or at least drop the shadow and make the rows transparent. If Cities goes flat, delete `SettingsCard` and the `Settings / Group header` component.

## Draft: Settings "Halachic times" row: Figma says "3 shown in day panel", app says "Shown in the day panel"
labels: figma

From TASK-57.4.5. The Figma Settings frames (Light/Dark/Hebrew) show the Halachic times supporting text as a count ("3 shown in day panel" / "3 מוצגים בחלונית היום"). The app shows the static `settings_halachic_times_shown` ("Shown in the day panel"). Either the app should show the count (more useful), or the Figma text should match the app. Only raise this if the owner wants the count; otherwise ignore it (Figma sample data needn't match).
