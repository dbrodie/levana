# Figma

> Retired 2026-12-23 (owner, TASK-136): Figma is no longer the design source. The design rules are in [specs/DESIGN.md](../DESIGN.md); this file is kept for history only.

Design source for the UI: [Levana — Android App UI](https://www.figma.com/design/E1IFrxKcldXbXnvXy5Nzhd). Design UI changes in Figma first, then implement them in Compose.

Copy on all pages follows [Terminology and formatting](../TERMINOLOGY.md), including full and compact halachic time names and Hebrew-only labels in Hebrew screens.

## File layout

- **Foundations / variables**: tokens. Each variable's Android code syntax names its theme value (e.g. `MaterialTheme.colorScheme.primary`).
- **Components**: one per shared composable. The description names the Compose source and its defaults.
- **Screens — Light / Dark / Hebrew (RTL)**: one section per feature. Dark and Hebrew show expected results only; Compose derives them from the theme and layout direction.
- **Onboarding**: reference pages plus a spec card per page. **Widgets**: Glance widgets, tile, launcher icon.

## Designing a change

Design work for a task goes on its own page named after the task (e.g. "TASK-57.2 — Redesign the day sheet and Zmanim screen"), built from instances of the existing components, variables and text styles; local building blocks go in a "Building blocks" section on that page. The Components and Screens pages are the production design and change only when the owner accepts the design: then the building blocks move into Components and the frames replace the old ones in Screens (TASK-52.4 and TASK-57.2 set the precedent).

## Implementing a design

1. Read the frame through the Figma MCP (`get_design_context`, with the `figma-design-to-code` skill).
2. Map variables and text styles to `ui/theme/` and add missing tokens there first. Never hardcode values.
3. Reuse the composable behind each component instance. Build a new composable only if it's a new component.
4. Strings go in `values` and `values-iw`; the Hebrew frames show the expected text.
5. Verify on the emulator (`android-debug` skill) in light, dark and Hebrew against the frames.
6. If the implementation must deviate, update Figma so it stays accurate.

## Icon map

Every icon the app draws is defined once, by meaning, in `ui/icons/LevanaIcons.kt` (TASK-57.37). `IconMapGuardTest` fails if code under `ui/` or `widget/` names `Icons.*` or `R.drawable.ic_*` directly. Figma uses the matching `icon/*` components on the Components page. Observance and holiday kinds get their icon only through `LevanaIcons.observance()`. Content icons are Outlined. Drawer icons are Outlined, and Filled for the selected destination or city (M3). Personal and device events have no icon; they get a colour bar (TASK-57.4.6).

| Meaning | `LevanaIcons` | Material icon | Figma component |
|---|---|---|---|
| Candle lighting (Agenda, month-grid chip, day sheet, Settings offset and notification) | `CandleLighting` | Material Symbols candle (`res/drawable/ic_candle.xml`) | `icon/candle_outlined` |
| Havdalah (only) | `Havdalah` | `Outlined.LocalFireDepartment` | `icon/local_fire_department_outlined` |
| Shabbat / parasha | `Shabbat` | `AutoMirrored.Outlined.MenuBook` | `icon/menu_book_outlined` |
| Tonight preview (day sheet) | `Tonight` | `Outlined.DarkMode` | `icon/dark_mode_outlined` |
| Rosh Chodesh | `RoshChodesh` | `Outlined.NightsStay` | `icon/nights_stay_outlined` |
| Any other holiday, incl. Chanukah, Torah and minor days (also the holiday notification setting) | `Holiday` | `Outlined.Celebration` | `icon/celebration_outlined` |
| Fast | `Fast` | `Outlined.NoFood` | `icon/no_food_outlined` |
| Omer | `Omer` | `Outlined.Stars` | `icon/stars_outlined` |
| Modern Israeli holiday (and its setting) | `ModernIsraeliHoliday` | `Outlined.Flag` | `icon/flag_outlined` |
| Halachic times (Settings) | `HalachicTimes` | `Outlined.Schedule` | `icon/schedule_outlined` |
| Yahrzeit rules (Settings) and the walkthrough's sample yahrzeit; unchanged until Settings icons are decided | `Yahrzeit` | `Outlined.WbTwilight` | `icon/wb_twilight_outlined` |
| Personal events notification setting | `PersonalEvents` | `Outlined.Event` | `icon/event_outlined` |
| Drawer: Month / Agenda / My events / Settings | `Month` / `Agenda` / `MyEvents` / `Settings` | `CalendarViewMonth` / `ViewAgenda` / `Event` / `Settings`, Outlined or Filled when selected | `icon/<name>_outlined` / `icon/<name>` |
| Drawer: device location / saved city | `CurrentLocationCity` / `City` | `GpsFixed` / `LocationOn`, Outlined or Filled when selected | `icon/gps_fixed(_outlined)` / `icon/location_on(_outlined)` |
| Drawer: Manage cities | `ManageCities` | `Outlined.Edit` | `icon/edit_outlined` |

The remaining entries (Settings, About, walkthrough, and actions such as back, menu, more options, search, add, previous/next) map one name to one Material icon and are listed in `LevanaIcons.kt`.
