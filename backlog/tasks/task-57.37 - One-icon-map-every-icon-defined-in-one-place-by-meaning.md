---
id: TASK-57.37
title: 'One icon map: every icon defined in one place, by meaning'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-18T07:46:44Z'
updated_date: '2026-12-18T09:00:31Z'
labels:
  - design-review
  - ui
  - store-listing
dependencies: []
parent_task_id: TASK-57
priority: medium
ordinal: 131000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-18), split out of TASK-57.12 item 2.

**Goal.** All icons the app draws are defined in one Kotlin file (e.g. `ui/icons/LevanaIcons.kt`), named by what they mean, not by their Material name: `LevanaIcons.CandleLighting`, `.Havdalah`, `.Shabbat`, `.RoshChodesh`, `.Holiday`, `.Fast`, `.Omer`, `.ModernIsraeliHoliday`, `.HalachicTimes`, `.Delete`, `.Search`, and so on. Screens, the day sheet, the Agenda, the month-grid chips, the date picker, Settings, the drawer, About, the walkthrough and the widgets only use these names. Changing an icon later means one edit, and the same thing always gets the same icon. Map observance and holiday kinds to icons through one function in that file, not with per-screen `when` blocks.

**Consistency fixes that come with it.** These follow decisions already made:
- Candle lighting = the candle (`R.drawable.ic_candle`, TASK-57.4.10) everywhere. Today the Agenda, Settings and walkthrough use the sunset icon `WbTwilight`.
- Havdalah = the flame (`LocalFireDepartment`, TASK-57.4.10) everywhere. Today the Agenda's Havdalah card uses `NightsStay`. The day sheet's "Tonight of …" preview card uses `DarkMode`; that is a different concept (`LevanaIcons.Tonight`), so keep it distinct from Havdalah and Rosh Chodesh.
- The flame means only Havdalah. Chanukah moves to `Celebration` like the other rabbinic holidays (the day sheet uses the flame for it today).
- Rosh Chodesh = `NightsStay` only. Shabbat/parasha = `AutoMirrored.Outlined.MenuBook`. Fasts = `NoFood`. Omer = `Stars`. Other holidays = `Celebration`. Modern Israeli holidays = `Flag`.
- Settings: the six rows that all use the sunset icon (Halachic times, candle lighting offset, and four yahrzeit rows) each get a fitting icon. Candle offset takes the candle. Halachic times and the yahrzeit rows get distinct icons; the agent proposes them and the owner picks.
- Content icons are Outlined. The drawer follows M3: Outlined, with Filled only for the selected destination, or all Outlined.
- Personal and device events stay icon-less (colour bar, TASK-57.4.6), and yahrzeits get no special icon (owner, TASK-57.4.6).

**Out of scope:** notification small icons and the launcher icon (resources, not Compose), and the 11sp text floor (stays in TASK-57.12).

**Guard.** Add a unit test that fails if `Icons.` or `R.drawable.ic_` is referenced from Kotlin under `ui/` or `widget/` outside the icon file, so new code can't bypass it. If a generic action icon (back, menu, more) needs an exception, list it in the test with a reason; prefer putting those in the map too.

**Figma.** Update the instances whose icon changes on the Light, Dark and Hebrew pages (Agenda cards, Day sheet cards, Settings list items, drawer). Add a short "Icon map" table to `specs/FIGMA.md` or the Components page that mirrors the code.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 One file defines every icon the app draws by meaning; no screen or widget references Icons.* or R.drawable.ic_* directly, enforced by a unit test
- [x] #2 Candle lighting is the candle, Havdalah the flame, Rosh Chodesh NightsStay, Chanukah Celebration, in the Agenda, day sheet, month grid, date picker, Settings, walkthrough and widgets
- [x] #3 The six Settings rows that shared the sunset icon each have a fitting icon chosen by the owner
- [x] #4 Content icons Outlined; the drawer follows the M3 selected/unselected pattern
- [x] #5 Figma instances and an icon-map table updated; baselines re-recorded; full gate passes; verified on an emulator EN+HE
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
**Owner decisions (2026-12-18, asked in this task):** Halachic times = clock (`Outlined.Schedule`). The four yahrzeit rows keep the sunset icon on purpose, through one map entry (`LevanaIcons.Yahrzeit`); whether Settings rows need icons at all goes to a separate task. Drawer: M3 pattern (Outlined, Filled for the selected destination), as AC #4 says.

**Inventory (before the change)**, every icon reference under `ui/` and `widget/`:
- Widgets (`widget/*`): no icons. Nothing to migrate.
- Month grid `ui/calendar/DayChipView.kt`: candle chip `R.drawable.ic_candle`, havdalah chip `Outlined.LocalFireDepartment`.
- Top bar `ui/calendar/CalendarTopBarActions.kt`: Menu, ArrowDropDown (go to date), Search, Add (event), MoreVert, plus the custom `TodayOutline` ImageVector (today with day number). `ui/navigation/LevanaTopBar.kt`: Menu, AutoMirrored ArrowBack. `ui/SearchTopBar.kt`: ArrowBack, Close (clear).
- Agenda `ui/agenda/AgendaScreen.kt`: holiday card NoFood (fast) / Celebration (all other holidays, incl. Rosh Chodesh and modern Israeli); candle lighting **WbTwilight**; Shabbat MenuBook; Havdalah **NightsStay**. Events: no icon (bar).
- Day sheet `ui/daydetail/DayDetailScreen.kt`: Shabbat MenuBook; observance via a local `when` (Rosh Chodesh NightsStay, Chanukah **LocalFireDepartment**, fast NoFood, else Celebration incl. modern Israeli); Omer Stars; Tonight card DarkMode; previous/next day KeyboardArrowLeft/Right; "All halachic times" ArrowForwardIos.
- Date picker `ui/datepicker/HebrewDatePickerDialog.kt`: holiday chip by category (TORAH **AutoAwesome**, RABBINIC Celebration, FAST NoFood, MINOR **Event** — incl. Rosh Chodesh, MODERN_ISRAELI Flag); input/calendar mode Edit / CalendarToday; year list ArrowDropUp/Down; month KeyboardArrowLeft/Right. `HebrewDateField.kt`: EditCalendar.
- Settings `ui/settings/SettingsScreen.kt`: Location LocationOn, device calendars CalendarMonth, Halachic times **WbTwilight**, Israel/Diaspora Public, modern holidays Flag, candle offset **WbTwilight**, four yahrzeit rows **WbTwilight**, language Language, theme DarkMode, wallpaper Wallpaper, palette Palette, contact birthdays Person, About Info, chevrons ArrowForwardIos. `NotificationsSection.kt`: candle-lighting notification NotificationsActive, holiday notification Event, fasts NoFood, personal events Person, Omer Stars, chevron. `SettingsStepperRow.kt`: Remove/Add. `LocationsSettingsScreen.kt`: LocationDisabled/GpsFixed/GpsNotFixed (device location status), LocationOn, Delete, Add. `DeveloperSettingsScreen.kt`: CalendarMonth, RestartAlt, BugReport. `AboutScreen.kt`: SystemUpdate, AutoStories, PrivacyTip, Description, Public.
- Drawer `ui/navigation/AppDrawer.kt`: all **Filled**: Month CalendarViewMonth, Agenda ViewAgenda, My events Event, active city LocationOn, expand ExpandLess/More, device location GpsFixed, saved city LocationOn, Manage cities Edit, Settings Settings.
- Walkthrough `ui/walkthrough/*`: permissions MyLocation, NotificationsActive, Contacts, CalendarMonth; CheckCircle (granted); illustrations: MenuBook (Shabbat), MyLocation, Check, Add, Public, KeyboardArrowLeft/Right, FavoriteBorder (anniversary), WbTwilight (sample yahrzeit), Cake + Person badge (birthday), Notifications, Lock, CheckBox/CheckBoxOutlineBlank, CalendarMonth.
- Events `ui/events/*`: MoreVert, Add, Person (birthday), CalendarMonth (empty state), ArrowForwardIos. `ui/birthday/ContactBirthdayScreen.kt`: Person, Info. `ui/location/CityPickerScreen.kt`: Check.

**Plan**
1. New `ui/icons/LevanaIcons.kt`: `object LevanaIcons` with one entry per meaning (observances, actions, navigation, settings rows, drawer destinations, walkthrough illustration glyphs). Candle via `ImageVector.vectorResource(R.drawable.ic_candle)` (a `@Composable` getter) so every entry is an `ImageVector`; `TodayOutline` moves in as `LevanaIcons.TodayOutline`. `enum ObservanceKind` (CANDLE_LIGHTING, HAVDALAH, SHABBAT, TONIGHT, ROSH_CHODESH, HOLIDAY, FAST, OMER, MODERN_ISRAELI_HOLIDAY) with `ObservanceKind.of(holiday)`, and one `@Composable fun LevanaIcons.observance(kind)` — the only kind→icon mapping. Drawer destinations as `LevanaIcons.Destination(outlined, filled)` pairs with `icon(selected)`.
2. Migrate every call site above; delete the per-screen `when` blocks (`observanceIcon`, `categoryIcon`, Agenda's fast/celebration choice).
3. Consistency fixes: candle lighting = candle (Agenda, Settings candle offset, candle notification row); Havdalah = flame (Agenda); Chanukah = Celebration (day sheet); Rosh Chodesh = NightsStay (Agenda, date picker); modern Israeli = Flag (Agenda, day sheet); Torah holidays and other MINOR days = Celebration in the date picker (was AutoAwesome / Event); holiday notification row = Celebration; Halachic times = Schedule; Tonight = DarkMode (unchanged, own entry); yahrzeit rows unchanged (`LevanaIcons.Yahrzeit` = WbTwilight, also the walkthrough's sample yahrzeit card).
4. Outlined everywhere for content icons; drawer items Outlined, Filled when selected (destinations and city items). Generic action glyphs (back, menu, more, add, search, close, arrows, check) stay their current style, in the map.
5. Guard `app/src/test/.../ui/icons/IconMapGuardTest.kt`: scans `app/src/main/java/**/ui/**` and `**/widget/**` `.kt` files; fails on `\bIcons\.`, `R.drawable.ic_` or `import androidx.compose.material.icons` outside `LevanaIcons.kt`, listing file:line. No exceptions needed.
6. Re-record changed Roborazzi baselines, delete orphans, full gate + `:app:verifyRoborazziDebug`.
7. Emulator (one headless) EN light + HE dark: Agenda, day sheet (Shabbat, a holiday, Chanukah), month grid, date picker, Settings, drawer. Evidence under `/Users/daniel/.paseo/evidence/task-57.37/`.
8. Figma: changed instances on Light/Dark/Hebrew + an "Icon map" table in `specs/FIGMA.md`.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
**Owner decisions (2026-12-18):** Halachic times = clock (`Outlined.Schedule`). The four yahrzeit rows were deliberately left as they were (sunset icon, one map entry `LevanaIcons.Yahrzeit`), pending a separate task on whether Settings rows need icons at all (proposed in `backlog/handover/TASK-57.37.md`). Drawer: M3, Outlined with Filled for the selected destination (AC #4).

**Implemented** (commits 7be3d133, cf7fbdce on `task-57.37-icon-map`):
- `ui/icons/LevanaIcons.kt`: every icon by meaning. The candle comes from `ImageVector.vectorResource(R.drawable.ic_candle)` (a `@Composable` getter), so every entry is an `ImageVector`. `TodayOutline` moved in from `CalendarTopBarActions`. `ObservanceKind` plus the single `LevanaIcons.observance(kind | holiday)` maps kinds to icons. `ObservanceKind.of(name, category)` gives Rosh Chodesh → ROSH_CHODESH, FAST, MODERN_ISRAELI → MODERN_ISRAELI_HOLIDAY, everything else → HOLIDAY. Drawer icons are `LevanaIcons.Selectable(outlined, filled).of(selected)`.
- All 24 files under `ui/` migrated; the per-screen `when` blocks are gone (`observanceIcon`, `categoryIcon`, the Agenda's fast/celebration choice). Widgets draw no icons, so there was nothing to migrate there. Stale icon imports removed from `CalendarScreen.kt`.
- Consistency fixes:
  - Candle lighting = candle in the Agenda, the Settings offset row and the candle-lighting notification row.
  - Havdalah = flame on the Agenda card.
  - Chanukah = Celebration in the day sheet.
  - Rosh Chodesh = NightsStay in the Agenda and the date picker.
  - Modern Israeli days = Flag in the Agenda and the day sheet.
  - Date picker: Torah holidays (was AutoAwesome) and minor days (was Event) = Celebration.
  - Settings: holiday notification = Celebration; personal-events notification = Event (same as the drawer's My events).
  - Drawer: Outlined, Filled when selected, for destinations and cities.
  - Contact-button glyph Outlined; walkthrough Birthday = `Outlined.Cake`.
- Guard: `IconMapGuardTest` scans `src/main/java/**/ui|widget/**.kt` (excluding the map) for `\bIcons.`, `import androidx.compose.material.icons.` and `R.drawable.ic_`, and has no exceptions. It caught the stale `CalendarScreen` imports on its first run. `ObservanceKindTest` covers the kind mapping.
- `specs/FIGMA.md`: new "Icon map" section with a table mirroring the code.

**Verification**
- Gate on 7be3d133 and again on cf7fbdce: `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` passed, `checkScreenshotBaselines` passed (no orphans). 78 baselines re-recorded, none added or removed. Before/after images: `/Users/daniel/.paseo/evidence/task-57.37/baselines/`.
- Emulator (one headless `Levana_Agent_Template_API_36_1`, debug APK of 7be3d133; cf7fbdce only renames the Developer settings entry, same glyph, baselines unchanged). Evidence in `/Users/daniel/.paseo/evidence/task-57.37/emulator/`:
  - English light: month grid (candle and flame chips); day sheet Dec 5 (Shabbat with Chanukah) and Dec 11 (Shabbat, Chanukah = Celebration, Rosh Chodesh = NightsStay); date picker chips (Chanukah = Celebration, 10 Tevet = NoFood); drawer (Month Filled when selected, others Outlined); Agenda (candle, NoFood, Rosh Chodesh Shevat = NightsStay); Settings (clock, candle offset, notification rows).
  - Hebrew dark: the same set (`he_*`). The drawer shows Agenda Filled when selected.
  - Limitations: the Agenda's standalone Havdalah card (end of Yom Tov) isn't in this date range, so it is covered by code and unit tests only. The host load average was 45–55 (other agents' emulators and Gradle), which caused system-wide ANRs (System UI, GMS, launcher, system_server restart) during the language switch, Levana included. They are environmental and unrelated to this change (`emulator/anr_fatal.txt`). The emulator was stopped afterwards.
- Figma (file E1IFrxKcldXbXnvXy5Nzhd):
  - New components on the Components page: `icon/schedule_outlined`, `icon/calendar_view_month_outlined`, `icon/view_agenda_outlined`, `icon/settings_outlined`, `icon/edit_outlined`, `icon/gps_fixed_outlined` (paths decoded from the Compose 1.7.6 icons, colour bound to the same variable as the other icons).
  - Instances swapped: 64 on Screens — Light, 63 on Dark, 22 on Hebrew. These are the Agenda candle and Rosh Chodesh cards, the day sheet's Chanukah card, the Settings Halachic times, candle offset and notification rows, the Locations device-location row, and the drawer's unselected items (via the Drawer item `Icon` property).
  - The `Drawer item` Selected=false variants now default to Outlined, and the component description states the rule.

Store listing: shot 4 (Agenda candle-lighting cards: sunset → candle) and shot 8 (drawer items now Outlined when not selected); shot 7 only if the picked date shows a holiday chip.

CI run 50260900185 passed on master (156d67e2e1aedc0080f0fa7facce5562123d60e2).
<!-- SECTION:NOTES:END -->
