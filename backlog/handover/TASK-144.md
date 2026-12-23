## Draft: Agenda date rail: follow the month grid's today pill
labels: agenda, design

TASK-144 replaced the month grid's filled primary circle for today with a primaryContainer pill around both day numbers (`TodayPill` in `ui/calendar/CalendarScreen.kt`; specs/DESIGN.md "Month cell"). The Agenda date rail (`DateRail` in `ui/agenda/AgendaScreen.kt`) still marks today with its own filled `primary` circle and `onPrimary` number, so the two screens now mark today differently. The coordinator is asking the owner about it separately. Proposal: decide whether the Agenda rail should use the same pill (primaryContainer, bold onPrimaryContainer number) or keep the circle, and record the rule in DESIGN.md. The Month widget (`widget/MonthWidget.kt`, a primaryContainer-tinted cell with a primary bold number) and the Hebrew date picker (a 1dp primary ring) also differ, and could be considered in the same decision. Originating task: TASK-144.

## Draft: Month grid: today's small date is left out on most Hebrew-month days
labels: calendar, design

With TASK-144's pill (option 2, the owner's choice), when today's two numbers don't fit in the pill with its padding, the pill holds only the main number and today's small number is not shown. On a 393dp phone this happens on most Hebrew-month-mode days from י״א up (the bold Hebrew day is about 29-32dp of the cell's 45dp), and at large fonts (the grid caps at 1.3x). Today's full date is still in the header, the day sheet and the cell's content description. In Gregorian mode on two-digit days the two numbers fit, but only 1dp apart, as in the render the owner chose (/tmp/task-144/final/2_hug_zoom.png). Proposal: only if the owner finds either case a problem in use, revisit it (for example, regular weight for today's main number in Hebrew-month mode, which saves about 2dp). Originating task: TASK-144.

## Draft: dayinfo --render: select a day other than today, and render at a higher density
labels: tooling

For TASK-144's design comparisons I needed two things scripts/dayinfo --render can't do, so I patched `tools/DayInfoRender.kt` and `DayInfoRenderOptions.kt` temporarily (not committed): (1) render the month with another day selected (today without the selection outline), by clicking the day before; (2) render at xxhdpi instead of mdpi, so crops at 6x show the spacing between text and shapes. Proposal: add `--select DATE` (the selected day, default today) and `--density mdpi|xhdpi|xxhdpi` (default mdpi, so existing outputs are unchanged) to dayinfo --render, documented in docs/DEVELOPMENT.md "Day info". Originating task: TASK-144.
