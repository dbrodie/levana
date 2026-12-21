## Draft: Figma: update Hebrew Israel/Diaspora, candle-lighting and holiday "Days before" wording to TASK-129
labels: figma, design, i18n, terminology

TASK-129 changed app wording (owner decision 2026-12-21, now in specs/TERMINOLOGY.md):
- Hebrew Israel/Diaspora is always ארץ ישראל / חוץ לארץ (never ישראל alone or חו״ל): Settings row title "ארץ ישראל / חוץ לארץ", the walkthrough Israel/Diaspora page and its sample card, the day sheet festival count ("יום 2 מתוך 8 · חוץ לארץ"), the candle-lighting local-custom summary.
- Candle-lighting second choice: "A fixed number of minutes" / "מספר דקות קבוע"; summary "Fixed: N min before sunset, everywhere" / "קבוע: N דק׳ לפני השקיעה בכל מקום".
- Holiday "Days before" stepper at 0: "On the eve" / "בערב החג" (event reminders keep "On the day").

Figma frames were not checked live in TASK-129. The 2026-11-01 design review (specs/reviews/2026-11-01-figma-design-review.md, R6) quotes the RTL Settings frame (50:1302) with "ארץ ישראל / חו״ל", so at least that frame shows the old words; the Hebrew day sheet festival count, walkthrough page and candle-lighting dialog frames probably do too. Proposal: update the text in those frames to match the app (reference renders: the TASK-129 baselines settings_main_1_top_he_dark, settings_dialog_israel_mode_he_dark, settings_dialog_candle_lighting_own_*, settings_notifications_hours_before_*, walkthrough_israel_diaspora_he_dark).
