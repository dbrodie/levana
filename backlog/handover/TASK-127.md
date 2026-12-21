## Draft: Today widget may clip its full layout at the 250×110 dp breakpoint
labels: widgets, bug-candidate

Found while adding `widgets` to `scripts/dayinfo --render` (TASK-127). The Today widget picks its full layout (Hebrew date, Gregorian date, next zman, candle lighting/havdalah row) once the widget is at least `TodayWidget.FULL` = 250×110 dp. Rendered with the widget's own `provideGlance` (Glance `GlanceAppWidget.compose`) under Robolectric native graphics at exactly 250×110 dp, the content needs about 175 dp of height: the next-zman time is cut in half and the Shabbat row is not visible. At 250×200 dp everything fits.

Evidence (2026-12-25, New York, en): `/tmp/task-127/evidence/widget-today_2026-12-25_new-york_en.png` (250×110, clipped) and `/tmp/task-127/evidence/widget-today-tall_2026-12-25_new-york_en.png` (250×200, whole).

Not confirmed on a device: Robolectric's fonts and a launcher's real cell sizes may differ, and many launchers give a 4×2 widget more than 110 dp of height. Proposal: check on an emulator with the widget resized to its smallest full size (4×2 on a small grid); if it clips there, raise the FULL breakpoint's height or add a middle size without the Shabbat row.

## Draft: dayinfo --render could include the Today and Zmanim widgets
labels: tooling, widgets

`scripts/dayinfo --render widgets` (TASK-127) renders only the Month widget, which matches its baselines pixel for pixel. The Zmanim widget's rows are a Glance `LazyColumn`, i.e. a RemoteViews collection; under Robolectric `RemoteViews.apply` leaves the list empty, so only the header renders (`/tmp/task-127/evidence/widget-zmanim_2026-12-25_new-york_en.png`). The Today widget renders, but what it shows depends on the size the launcher gives it (see the draft above), so a single fixed size would mislead. Proposal: for the Zmanim widget, render the list rows by composing the row content directly (or expand `RemoteCollectionItems` by hand in the test); for the Today widget, pick documented launcher sizes (e.g. 4×2 on a 5-column Pixel grid) once the clipping question is settled.
