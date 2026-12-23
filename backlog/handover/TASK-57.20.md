# TASK-57.20 handover

## Draft: Settings' App language has no English choice on a Hebrew device
labels: settings, language, walkthrough

Found during TASK-57.20. Settings → App language offers only "System default" and "Hebrew" (`ui/settings/AppLanguage.kt`, `SettingsViewModel`). On a device whose own language is Hebrew, both mean Hebrew, so a user there cannot pick English in Settings. The walkthrough's new language choice (page 1) offers עברית and English, and for English on a Hebrew device it sets the per-app locale to `en` (`AndroidWalkthroughDevice.setAppLanguage`). Settings then reads that as "System default", which is wrong on that device: the system default is Hebrew, and choosing it switches the app back to Hebrew. Repro: system language Hebrew → walkthrough page 1 → English → Settings → App language shows "System default". Proposal: give `AppLanguage` an English option (stored as `en`) shown when the system language is Hebrew, or always; label the rows each in its own language as the walkthrough does.

## Draft: Month grid cuts long parasha names on phones
labels: calendar, month-grid, design-review

Found during TASK-57.20, while drawing the walkthrough's sample month with the real `DayCell` at phone width. A parasha chip on a 360–393dp phone shows about six characters at 9sp bold, so "Chayei Sarah" is "Chayei…", and "Lech Lecha" and other two-word names are cut too (English; the Hebrew names mostly fit). The day sheet shows the full name. The walkthrough now shows a single week (Vayera, which fits) to avoid it. Proposal: decide with the owner whether the grid should use a short form of long parasha names (as printed luachs do), let the chip wrap to two lines when the cell has room, or keep the ellipsis.

## Draft: Agenda's Shabbat line cuts "Havdalah 5:16 PM · Jerusalem time" in a narrow list
labels: agenda, ui, large-screen

Found during TASK-57.20. TASK-57.20 lets the Agenda's candle-lighting basis wrap to two lines instead of being cut ("40 min before sun…" on a 360dp phone and in the two-pane list at 40%). The Shabbat card's secondary line, havdalah with the city's clock, still has one line and is cut in the same narrow list: `app/src/test/screenshots/listdetail_agenda_fold8_ultra_inner_portrait_list_40_en_light.png` shows "Havdalah 5:16 PM · Jerusale…". Proposal: give the Shabbat card's secondary line two lines as well (`CardContent.secondaryMaxLines`), or put the city's clock on its own line as candle lighting does (TASK-125.3).
