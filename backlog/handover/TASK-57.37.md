## Draft: Settings icons: decide whether Settings rows carry leading icons, and which
labels: design-review, ui, settings

Owner question raised during TASK-57.37 (2026-12-18): do the Settings rows need leading icons at all? TASK-57.37 left the Settings icons as they were except where its consistency rules applied (Halachic times = clock, candle-lighting offset and the candle-lighting notification = candle, holiday notification = Celebration, personal-events notification = Event). Open points for this decision:
- The four yahrzeit rows still share the sunset icon (`LevanaIcons.Yahrzeit` = `Outlined.WbTwilight`, also the walkthrough's sample yahrzeit card), by owner decision pending this task.
- "Developer settings" uses a person glyph (`LevanaIcons.DeveloperSettings` = `Outlined.Person`), which reads like the contact icon; a code/build glyph (e.g. `Outlined.Code`, `Outlined.DeveloperMode`) would fit better if rows keep icons.
- "Theme" uses `Outlined.DarkMode`, the same glyph as the day sheet's Tonight card (`LevanaIcons.Tonight`).
Every icon is now a single entry in `ui/icons/LevanaIcons.kt`, so whatever is decided is one edit there plus the Figma `Settings / List item` instances (Light, Dark, Hebrew). Evidence: `/Users/daniel/.paseo/evidence/task-57.37/emulator/en_settings_combined.png`, `he_11_settings_notifications.png`.
