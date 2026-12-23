# TASK-138 handover

## For DRAFT-76 (add to its description; not a new draft)

Findings from TASK-138 for the "one place for every calculation" review:

1. **The repository APIs still take the context as loose parameters, with defaults.** `CalendarRepository` and `ZmanimRepository` take `inIsrael`, `method`, `location` and `candleLighting` separately. Most of them default to `inIsrael = false`, `method = ZmanimMethod.DEFAULT` and `candleLighting = LocalCustom`. A new caller that leaves one out silently gets the Diaspora or the default method, the same failure TASK-138 fixed for `JewishCalendar`. TASK-138 routed every app caller through `CalendarContext`, but kept the signatures, because about 300 test calls rely on the defaults. Proposal: take `CalendarContext` (or no defaults) in the calculation layer. Tests can build one with `calendarContext(location, inIsrael, method, candleLighting)` in `app/src/test/.../TestCalendars.kt`.
2. **Literal Diaspora flags for mode-independent reads.** Some calls pass `inIsrael = false` because the value they read is the same in both modes:
   - `planOmerReminders` (the Omer day, `DailyNotificationWorker.kt`).
   - `ZmanimRepository.getFastTimes` (fast days).
   - `OmerCountText.hebrewOmerDay`.
   Each has a comment saying so. A calculation-layer API that needs no mode for these would remove the flags.
3. **`buildDayCards(…, isInIsrael)`** (ui/daydetail/DayCards.kt) takes the mode as its own parameter beside a `dayInfoOn` that already embeds it. Its two callers (`DayDetailViewModel`, dayinfo) pass the same context's value, but nothing ties them together.
4. **Modern holidays default differently in the two repositories.** `CalendarRepository` defaults `showModernIsraeli = true`, while `ZmanimRepository` builds its calendars with modern holidays off. Both are harmless today, since holy days and fasts are never modern holidays, but there are two defaults for one setting.

## Draft: Route the walkthrough illustrations' Hebrew dates through HebrewCalendar after TASK-57.20
labels: architecture, walkthrough

Origin: TASK-138. `ui/walkthrough/WalkthroughIllustrations.kt` builds `JewishCalendar(date)` directly in two places, `jewishDate()` and `parasha()`. It is the one listed exception in `CalendarContextSourceTest` ("a JewishCalendar is constructed only by the calendar context").

It is correct today: the samples are fixed Shabbatot in Oct–Nov 2026 (Vayera, Chayei Sarah), when the Israel and Diaspora parasha cycles agree, and the date text needs no mode. TASK-138 left the file alone because TASK-57.20 was reorganising the walkthrough in parallel.

Proposal, once TASK-57.20 has merged:
- Use `JewishDate` for the date-only reads.
- Use `HebrewCalendar.of(…, inIsrael = <the page's mode or false>, …)` for the parasha.
- Remove the exception from `CalendarContextSourceTest`. Its stale-entry check fails until the exception is removed, so the guard forces that step.
