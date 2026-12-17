## Draft: Month/Agenda title still truncates at 200% font on the Fold8 Ultra cover and in long months on the Fold8 cover
labels: design-review, foldable

TASK-112 moved Search and Add event into a ⋮ menu when the widest month title of the year does not fit beside three actions. At 200% font some titles are too wide even for the compact bar (Today + ⋮), so they still truncate:

- Fold8 Ultra cover (411dp) at 200%: "November 2…" (baseline `app/src/test/screenshots/foldable_font200_calendar_fold8_ultra_cover_en_light.png`). The title is about 251dp at 44sp; the compact bar leaves 227dp.
- Fold8 cover (475dp) at 200%: November fits (251dp of 291dp), but "September 2026" (about 328dp) would truncate.

Widths were measured in `CalendarTopBarTest` (Robolectric native graphics, Roboto titleLarge Medium; "September 2026" is 164dp at 1×).

Proposal: when the widest title doesn't fit even the compact bar, cap the title's font scale, like the grid's `CappedFontScale`, so it fits. Alternatively, accept the ellipsis at 200%. Originating task: TASK-112.

## Draft: Month subtitle (other-calendar range) truncates on the cover displays at 200% font
labels: foldable

At 200% font on the Fold8 cover the subtitle beside the Hebrew|Gregorian selector reads "Cheshvan–Ki" (`foldable_font200_calendar_fold8_cover_en_light.png`), and on the Ultra cover it reads "Cheshv" (`foldable_font200_calendar_fold8_ultra_cover_en_light.png`). This predates TASK-112: the subtitle row was not changed. Proposal: let the subtitle wrap to two lines, or move the selector below it when the subtitle doesn't fit. Originating task: TASK-112 (seen while reviewing its baselines).
