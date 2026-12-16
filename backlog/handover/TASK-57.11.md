## Draft: Walkthrough sample texts truncate on a 12-hour clock
labels: walkthrough, design-review, store-listing

Found in TASK-57.11. The walkthrough illustrations now follow the device's 12/24-hour setting, and the 12-hour form is wider. Two cards that fitted with 24-hour samples now truncate (English, Robolectric baselines):
- Agenda illustration: the sample event "Dinner at the Levis" reads "Dinner at the Le…" beside "7:00 PM" (`app/src/test/screenshots/walkthrough_agenda_en_light.png`).
- Reminders illustration at 200% font on a 640dp-high phone: the first card's title reads "Candle lighting at 4:23 …" (`walkthrough_next_scroll_large_font_top.png`). At 100% it fits.
The real Agenda truncates long titles the same way, so this is cosmetic. Proposal: shorten the sample event name (both languages), or let the illustration's notification titles take two lines. Evidence: /Users/daniel/.paseo/evidence/task-57.11/roborazzi-compare/.

## Draft: Open screens and widgets don't pick up a 12/24-hour change until they recompose
labels: i18n, widgets

Found in TASK-57.11 on the API 36 emulator. Changing the system 12/24-hour setting is not a configuration change, so an open screen (e.g. the event editor's reminder time) keeps the old format until it is reopened, and widgets keep it until their next refresh (verified after `settings put system time_12_24`, which doesn't broadcast; the Settings app itself sends ACTION_TIME_CHANGED with EXTRA_TIME_PREF_24_HOUR_FORMAT, which was not tested here). Same behaviour as before TASK-57.11. Proposal: check whether TimeChangeReceiver refreshes widgets on ACTION_TIME_CHANGED when the user flips the setting in Settings, and recompose the activity's clock format on that broadcast if needed.
