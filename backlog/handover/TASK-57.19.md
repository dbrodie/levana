## Draft: Device-calendar colours converge after harmonise + tone mapping
labels: design-review, ui

Found while implementing TASK-57.19 (`calendarDisplayColor`, harmonise toward `scheme.primary` then T40 light / T80 dark, chroma capped at 48).
Several Google Calendar defaults become nearly identical, which makes calendars harder to tell apart in the agenda, day sheet and System calendars:
- Dark: Blueberry `#ABC7FF` vs Lavender `#A9C7FF`; Tomato `#FFB2B9`, Flamingo `#FFB2BD`, Tangerine `#FFB3B1` and the walkthrough FAMILY colour are within a few units of each other.
- Light: Banana becomes olive `#6B5F00`.
- Under a holiday theme or Material You the hues rotate toward that primary (up to 15°), so warm colours drift further together (e.g. Rosh Hashanah: Banana, Tangerine and Flamingo all read brown/gold; see `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/rh_light_agenda.png`).
Data: `/Users/daniel/.paseo/evidence/task-57.19/impl/harmonised-mcu.json`.
Proposal: decide whether distinguishability matters more than the M3 custom-colour recipe. Options: keep the input tone when it already passes 3:1, harmonise toward Levana's fixed primary instead of the holiday/wallpaper primary, or skip harmonisation and only tone-map.

## Draft: Primary-family chips merge with the selected day cell
labels: design-review, ui

Found in TASK-57.19. Chips now use `primaryContainer` / `onPrimaryContainer` (parsha, candles, Torah and Modern holidays). On the selected day the cell itself is `primaryContainer`, so those chips lose their outline and read as plain text (text contrast stays 7.2:1).
Evidence: `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/light_month_shabbat_selected.png`, `dark_month_shabbat_selected.png`.
Proposal: on the selected cell, draw primary chips on `surfaceContainerLowest`/`surface`, or use the inverse pair, so they keep a visible edge. Same decision needed in the Figma Day cell.

## Draft: primaryContainer and secondaryContainer are nearly the same colour
labels: design-review, ui

Found in TASK-57.19. With the generated scheme, light `primaryContainer` `#D5E5F2` and `secondaryContainer` `#D8E4F1` (dark `#3A4954` vs `#3D4852`) are almost identical, because the core primary `#3B4A55` and secondary `#5A6570` share hue and chroma. So Rabbinic chips (Chanukah, secondary) look like parsha/candle chips (primary), and the drawer's selected city card looks like a primary surface.
Evidence: `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/light_month_collapsed.png`; values in `new-scheme.json`.
Proposal: give the secondary core colour a distinct hue or more chroma (owner decision on brand), or map Rabbinic chips to a different family.

## Draft: Zmanim widget past times are only subtly different from upcoming times
labels: ui, widget

Found in TASK-57.19. Past times now use `onSurfaceVariant` (10.9:1 dark, 8.9:1 light) instead of `onSurface` at 50% (which failed contrast). The old code comment warned that this makes past vs upcoming harder to see; on the emulator the difference is visible but subtle.
Evidence: `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/dark_home_p2.png`, `light_home_widgets_p1.png`.
Proposal: add a non-colour cue for past rows (e.g. a smaller/regular weight time, a divider before the next zman, or hide rows older than the previous zman).

## Draft: Agenda tinted holiday cards still use a 16% alpha fill
labels: design-review, ui

Found in TASK-57.19's alpha sweep. `AgendaScreen.kt:635` builds the TINTED card fill as `tint.copy(alpha = 0.16f).compositeOver(surface)`. It is a fill, not text, so it does not break TASK-57.19's criterion, but it is the last hand-made tint left now that chips use container roles. Figma keeps the `tint/*-16` variables only for these cards (the 18% chip tints were removed in TASK-57.19).
Proposal: use the category's `*Container` role for tinted agenda cards, and remove the `tint/*-16` Figma variables if nothing else uses them.

## Draft: Six orphan event-reminder screenshot baselines are never recorded or verified
labels: testing, screenshots

Found while merging master into TASK-57.19 and re-recording all Roborazzi baselines.
`app/src/test/screenshots/event_reminder_{on,settings_off,time_dialog}_{en_dark,he_light}.png` were committed by TASK-10 (13d5d2d). TASK-69 later limited `ScreenshotHarness.BASELINE_VARIANTS` to EN_LIGHT and HE_DARK, so no test writes or verifies these six files any more. `recordRoborazziDebug` leaves them alone, and they still show the old hand-picked colours (dark surface #131517) after the TASK-57.19 scheme change, so they misrepresent the app.
Proposal: delete the six orphan PNGs, and add a check (e.g. a unit test or Gradle task) that fails when `app/src/test/screenshots` holds a baseline that no test produces.
