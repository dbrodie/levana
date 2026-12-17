## Draft: Month title truncates on the Fold8 cover display at 200% font
labels: design-review, foldable

With three top-bar actions on Month and Agenda (TASK-57.4.4: Search, Today, Add event), the month title has about 48dp less room. At 200% font scale on the Galaxy Z Fold8 cover display the Gregorian title truncates to "November 20…" (baseline `app/src/test/screenshots/foldable_font200_calendar_fold8_cover_en_light.png`); with the previous two actions "November 2026" just fitted, so this is a regression of this change at that extreme. At normal font scale on phones and the cover display the title fits. Proposal: cap the title's font scale like the grid's (`CappedFontScale`), or move Search into an overflow below a width threshold. Originating task: TASK-57.4.4.
