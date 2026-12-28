# Design

Levana's design language as the app implements it. The code is the source of truth: `ui/theme/` (colours, type, shapes), the shared composables below and `ui/icons/LevanaIcons.kt`. This file states the rules that code follows, so a change can be designed against them and checked with renders. Figma was the design source until 2026-12-23; its notes are in [archive/FIGMA.md](archive/FIGMA.md), for history only.

A change to how a screen looks is designed against this file and verified by comparing its renders to it ([How to check a screen](#how-to-check-a-screen)). A change that deliberately changes a rule updates this file in the same commit.

## Principles

- **Plain Material 3.** Use M3 components and theme roles as they are (`TopAppBar`, `ListItem`, `Card`, `AlertDialog`, `Switch`, the bottom sheet). Don't restyle them or invent new ones when an M3 component or one of the composables below fits.
- **Calm and neutral.** Cool slate surfaces and one muted accent; colour marks meaning (today, Shabbat, Yom Tov, an event's kind), not decoration. A holiday theme changes the accent only.
- **The information is the design.** Dates, times and names carry the screen: times are larger and on the trailing edge, labels are short (see [Copy](#copy)). Prefer leaving something out to showing a weak or unsupported value.
- **Every screen works in Hebrew RTL, dark, and at 200% font**, on a 360dp phone and a foldable. Nothing is designed for one of these only.
- **Same thing, same look.** One icon per meaning, one row pattern per kind of entry, one date and time format, shared across the app, widgets and walkthrough.

## Foundations

### Colour

- Use `MaterialTheme.colorScheme` roles only; never a hex value in a screen. The scheme comes from `levanaColorScheme` (`ui/theme/Theme.kt`), shared with the widgets. Precedence: holiday theme, then Material You (wallpaper colours, when the setting is on), then Levana's own light/dark scheme.
- Levana's scheme is generated (Material Color Utilities, tonal spot) from primary `#3B4A55`, secondary `#5A6570`, tertiary `#7A5B3A` and a cool slate neutral. Regenerate with `scripts/generate-colour-scheme.sh`; don't hand-edit roles.
- Holiday themes (`ui/theme/HolidayTheme.kt`) replace only the primary family (primary, primaryContainer and their on-colours). Surfaces stay neutral, so anything drawn on surface roles looks the same on every holiday.
- What the roles mean in Levana:
  - `primary`: the accent. Icons in day cards, section headers in Settings, the zman group label, the selected day's outline in the month grid, selected controls. Parasha chips and today's pill in the month grid use `primaryContainer`.
  - `tertiary` family: Shabbat and Yom Tov. Month cells are tinted toward `tertiaryContainer` (30% Shabbat, 75% Yom Tov; `dayCellTint`); a day card's highlight line is `tertiary`; personal-event and birthday chips use `tertiaryContainer`.
  - `onSurfaceVariant`: secondary lines (Hebrew subtitle, basis, notes, the Gregorian/Hebrew subtitle under a title).
  - `outlineVariant`: dividers and the outline of outlined cards.
  - `errorContainer`: fast chips.
  - Device-calendar colours go through `calendarDisplayColor` (harmonised to primary, tone 40 light / 80 dark, chroma ≤ 48), never drawn raw.
- Event kind is a 4dp colour bar (`EventBar`), not an icon: my events `primary`, birthdays `tertiary`, device events their calendar's colour.

### Type

`LevanaTypography` (`ui/theme/Type.kt`) is the M3 scale with the platform font (it pairs Latin with a matching Hebrew face and follows the device's font). Display/headline/titleLarge are Medium weight; titleMedium/titleSmall and all labels are SemiBold. Use the scale's styles; adjust weight only where noted.

| Style | Used for |
|---|---|
| `titleLarge` | Top bar titles |
| `titleMedium` | Times on the trailing edge (Agenda, Zmanim screen) |
| `titleSmall` | Day card titles (Bold), Settings section headers (`primary`) |
| `bodyLarge` | List and row primary text, event titles (Medium), zman names |
| `bodyMedium` | Secondary lines, day card subtitles and detail |
| `bodySmall` | Hebrew subtitle under an English zman name |
| `labelLarge` / `labelMedium` | Day card highlight; zman group labels (Bold, `primary`) |
| `labelSmall` | Badges; month grid chips use it at 9sp on an 11sp line (`DayChipView`) |

### Spacing and shape

- Spacing is a 4dp grid; the common steps are 4, 8, 12, 16, 24. Screen and card content padding is 16dp; gaps between cards 8–16dp; icon to text 12–16dp (`EventBarGap` = 14dp after a bar or icon in event rows).
- Touch targets are at least 48dp; list rows at least 48dp (event rows) or 56dp (Agenda cards).
- Shapes (`LevanaTheme`): extraSmall 4, small 12, medium 18, large 24, extraLarge 28dp. Cards use `shapes.medium`; walkthrough panels `shapes.large`; the day panel and sheet 28dp; month chips and the event bar a few dp.

### Surfaces

- Flat by default. Lists sit on `surface`/`background` with dividers, not in cards (Settings, Cities, the drawer). Top bars are `background`, `surfaceContainerLow` when scrolled.
- Cards group one thing that is read as a unit: a day card, a zman group, an Agenda entry, an editor section. Their container shows the kind:
  - Plain (`surface`, or `surfaceContainer` on the Zmanim screen): day cards, zman groups.
  - Outlined (`surface` + 1dp `outlineVariant`): ordinary Agenda entries (events, candle lighting).
  - Tonal (`surfaceContainerHigh`): Shabbat and Havdalah in the Agenda, the Tonight card.
  - Tinted (the accent at 16% over `surface`): holiday and fast entries in the Agenda (the holiday's tint, else `primary`).
- No tonal elevation; the bottom sheet has a 4dp shadow only.

## Layout

- **One column.** Every screen is a phone-style column, capped at `ContentMaxWidth` (640dp) and centred on wide windows (`Modifier.contentWidth()`, or `ContentWidthBox`'s gutter for lazy lists). The month grid is full width. On two-pane windows the Month and Agenda lists sit beside the day panel (`ListDetailPanes`, `DayPanel`).
- **Top bar.** `LevanaTopBar` for every route except the calendar (which has its own actions): title in `titleLarge`, one line, ellipsised; menu on drawer routes, back elsewhere; actions are icons with content descriptions, overflow in ⋮. Search screens use `SearchTopBar`.
- **Month and Agenda** share the toolbar (title with drop-down, Today, search/add, ⋮) and the Hebrew/Gregorian segmented button under it.
- **Month cell.** The day number (`titleMedium` 18sp) with the other calendar's day small beside it (9sp, `onSurfaceVariant`), then chips; Shabbat and Yom Tov tint the cell (`dayCellTint`). Today's two numbers sit together in a `primaryContainer` pill, bold main number in `onPrimaryContainer`, with visible space between the text and the pill's edge on every side (TASK-144, `TodayPill`). The pill never squeezes that space: when both numbers don't fit (most two-letter days in Hebrew-month mode, large fonts), it holds the main number alone and today's small number is left out; the header and day sheet show the full date. The selected day is a 2dp `primary` outline, so a holy day's tint shows when it is selected; today's pill stays clear of it. The pill does not change the cell's layout: every cell's chips start at the same height.
- **Day sheet.** A bottom sheet over the month with a drag handle and a ~185dp peek; header with previous/next day, the Gregorian date, then Hebrew date · city. Content is day cards, then halachic times, then events, each a card or a flat `EventRow` list.
- **Lists.** Rows are M3 `ListItem`s: headline, supporting text (the current value or what the setting does), trailing control (`Switch`, checkbox, or `OpenDetail` chevron for a row that opens a screen or dialog). The whole row is the touch target and one accessibility node.
- **No row icons in Settings** (TASK-57.38). Settings and its sub-screens (Notifications, Developer settings, About, Cities) have no leading icons; the section header and the words carry the meaning. Cities keeps two: the device-location status icon, which shows state, and the Add city plus. A row that belongs to the row above it (a notification's mode, time, days before) is indented with `SettingsSubRowIndent`.
- **Sections.** `SettingsSection`: full-width divider above, a `titleSmall` `primary` header; the last section of a screen has none.
- **Tables.** Reference data with a few columns (the candle-lighting customs page, TASK-143) is a table in a `surfaceContainer` card: a header row in the group-label style, then one row per thing the reader looks up (a place, not a value), its name first in `bodyLarge` and its values after it, rows divided by `outlineVariant`. Column widths are measured at the current font scale; when the longest name doesn't fit beside the other columns (a narrow phone at a large font), each row puts its values on a line under its name instead.
- **Dialogs.** M3 `AlertDialog`: title, a one-line explanation of what the choice changes, then radio rows (`OptionDialog`); OK/Cancel when the choice is applied on OK. Dates are picked only with `HebrewDatePickerDialog`.
- **Empty, error and permission states.** `CenteredMessage` for an empty list or search; a card with the explanation and `PermissionButton` / `PermissionBlockedNote` when a permission is missing or blocked.
- **Walkthrough.** Eight pages, one per feature or group of related features, the language choice first (TASK-57.20): title, body, a live illustration built from the app's own composables in an `IllustrationCard` (wrapped in `Decorative`), then the page's choices and permission asks, each in its own `surfaceContainerLow` panel (`shapes.large`). Dots for short runs and an "n of m" counter for long ones. App surfaces in an illustration are drawn at phone width and scaled down (`PhoneWidth`), and sample text wraps rather than being cut off.

### RTL and Hebrew

- Hebrew UI mirrors the whole layout; use start/end, never left/right, and `AutoMirrored` icons for anything directional (back, next, chevrons, the book icon). Times stay on the trailing edge (left in Hebrew).
- Hebrew UI shows Hebrew only: no English or transliterated subtitle. English rows may carry the Hebrew name as a secondary line (zman rows, parasha).
- Hebrew calendar dates use letters (`כ״א כסלו תשפ״ז`) through `HebrewDateText`; numbers and times use digits. Times follow the device's 12/24-hour setting.

### Font scaling and small screens

- Text scales with the system font up to 200%. Rows grow taller rather than truncating; a title that doesn't fit beside its trailing content goes above it.
- Fixed-size cells (month grid, date picker, walkthrough illustrations) cap their text at 1.3× with `CappedFontScale`; the same information is readable at full size elsewhere (day sheet, content descriptions).
- The smallest layouts are a 360dp phone and the Fold8 cover at 200%; check both for anything in a row.

## Components

Build new UI from these; add a shared composable only for a pattern that appears in more than one place, and name it here.

- `LevanaTheme` (`ui/theme/Theme.kt`): theme for every screen and preview; widgets use `levanaColorScheme`.
- `LevanaTopBar`, `SearchTopBar` (`ui/navigation/`, `ui/`): the top bars.
- `EventRow`, `EventBar`, `EventRowTitle`, `EventRowSecondary` (`ui/EventRow.kt`): any event or birthday entry, in a list or inside a card.
- `DayCard` (`ui/daydetail/DayDetailScreen.kt`): a day's observance card (Shabbat, holiday, Rosh Chodesh, Omer, fast, Tonight) with every key time it has: a fast with a second end, or a havdalah with a Rabbeinu Tam line, shows three (TASK-133.1). A Shabbat or Yom Tov run has one set of times, shown the same on its eve and on each of its days, on the day's first Shabbat or Yom Tov card: each evening's candle lighting with its basis, then the last day's havdalah and Rabbeinu Tam line, past ones included (`runKeyTimes`, TASK-145). A plain Shabbat's times have no day label; a run with Yom Tov labels each with its weekday ("Candle lighting, Thursday").
- `AgendaCard` (`ui/agenda/AgendaScreen.kt`): an Agenda entry in its outlined, tonal or tinted style.
- `SettingsSection`, `SettingsSwitchRow`, `SettingsCheckboxRow`, `SettingsStepperRow`, `OptionDialog` (`ui/settings/`): settings and any list of options.
- `ZmanimMethodOptions`, `ZmanimMethodDialog`, `ZmanimMethodRadioRow` (`ui/settings/ZmanimMethodChooser.kt`): the five zmanim methods as two-line radio rows (name, then its rule in `bodyMedium` `onSurfaceVariant`), each with a trailing info button to its details page; the walkthrough's `ZmanimMethodPanel` puts the same rows in its panel container, and its info buttons open the details page over the walkthrough in the page's overlay mode (its own top bar), back returning to the step (TASK-133.2). In Settings, Custom is a sixth row after an `outlineVariant` divider (TASK-134.2): before one is made it says what Custom is and ends in a chevron, and choosing it asks "Start from which method?" (`StartFromPresetDialog`, the five rows without buttons) and opens the Custom screen; once made it reads "Based on <preset>, with your changes", a tap selects it and its trailing `EditCustomMethod` button opens the Custom screen. The walkthrough has no Custom row.
- The Custom method screen and its editor sheet (`ui/settings/custommethod/`, TASK-134.2): cards as on the Zmanim screen and the details page. A `surfaceContainerHigh` summary card (based on which preset; times are for today in the city), a Magen Avraham card with the Magen Avraham day row, then a card per group. Each time row is its name (`bodyLarge`), its formula in short form (`bodyMedium` `onSurfaceVariant`), today's time (`titleMedium`, under the formula from 1.5× font) and a `Switch`; an off row stays in place, its name at 60% and formula at 38% alpha. `ChangedTag` (`secondaryContainer`, 6dp corners, `labelSmall`) marks a time that differs from the preset, there and on the details page. The five times with a Magen Avraham version have a leading-checkbox row under them. A tap opens a `ModalBottomSheet` (`surfaceContainerLow`): the time's name, a `surfaceContainerHigh` preview card (today by the draft, and by the preset with its formula), the kinds as `ChoiceChips`, the likely ones first, then a `surfaceContainer` card with the kind's settings: one-tap values as `ChoiceChips` with an "Other" number field, and the horizon, day, target and offset as chips. Then "Back to <preset>", with Cancel and Save pinned under a divider. The direction (before sunrise or after sunset) is the row's and stated, never asked. The Magen Avraham day is edited in the same sheet. The sheet takes focus itself on opening, so the keyboard waits for a tap on the field.
- `ChoiceChips` (`ui/settings/custommethod/CustomMethodComponents.kt`): a choice of a few, one tap each: M3 `FilterChip`s, single select with a check, wrapping onto more lines.
- `HebrewDatePickerDialog`, `HebrewDateField` (`ui/datepicker/`): the one date picker and the field that opens it.
- `PermissionButton`, `PermissionBlockedNote`, `NotificationsBlockedDialog` (`ui/PermissionSettings.kt`): permission asks.
- `CenteredMessage` (`ui/SearchTopBar.kt`): empty and no-result states.
- `contentWidth`, `ContentWidthBox`, `CappedFontScale` (`ui/LargeScreenLayout.kt`); `ListDetailPanes`, `DayPanel` (`ui/panes/`): wide windows and font caps.
- `IllustrationCard`, `Decorative`, `PageDots`, `PageCounter` (`ui/walkthrough/WalkthroughComponents.kt`): walkthrough pages.

## Icons

Every icon the app draws is defined once, by meaning, in `ui/icons/LevanaIcons.kt` (TASK-57.37). `IconMapGuardTest` fails if code under `ui/` or `widget/` names `Icons.*` or `R.drawable.ic_*` directly. Observance and holiday kinds get their icon only through `LevanaIcons.observance()`. Content icons are Outlined. Drawer icons are Outlined, and Filled for the selected destination or city (M3). Personal and device events have no icon; they get a colour bar (TASK-57.4.6). A new meaning gets a new name in `LevanaIcons`, even if it reuses a Material icon.

| Meaning | `LevanaIcons` | Material icon |
|---|---|---|
| Candle lighting (Agenda, month-grid chip, day sheet) | `CandleLighting` | Material Symbols candle (`res/drawable/ic_candle.xml`) |
| Havdalah (only) | `Havdalah` | `Outlined.LocalFireDepartment` |
| Shabbat / parasha | `Shabbat` | `AutoMirrored.Outlined.MenuBook` |
| Tonight preview (day sheet) | `Tonight` | `Outlined.DarkMode` |
| Rosh Chodesh | `RoshChodesh` | `Outlined.NightsStay` |
| Any other holiday, incl. Chanukah, Torah and minor days | `Holiday` | `Outlined.Celebration` |
| Fast | `Fast` | `Outlined.NoFood` |
| Omer | `Omer` | `Outlined.Stars` |
| Modern Israeli holiday | `ModernIsraeliHoliday` | `Outlined.Flag` |
| The walkthrough's sample yahrzeit | `Yahrzeit` | `Outlined.WbTwilight` |
| Drawer: Month / Agenda / My events / Settings | `Month` / `Agenda` / `MyEvents` / `Settings` | `CalendarViewMonth` / `ViewAgenda` / `Event` / `Settings`, Outlined or Filled when selected |
| Drawer: device location / saved city | `CurrentLocationCity` / `City` | `GpsFixed` / `LocationOn`, Outlined or Filled when selected |
| Drawer: Manage cities | `ManageCities` | `Outlined.Edit` |

The remaining entries (Cities' device-location status, permissions, walkthrough, and actions such as back, menu, more options, search, add, previous/next) map one name to one Material icon and are listed in `LevanaIcons.kt`.

## Copy

Words follow [TERMINOLOGY.md](TERMINOLOGY.md) (glossary, full and compact zman names, dates and numbers), [LANGUAGE_RULES.md](LANGUAGE_RULES.md) (English versus transliteration) and [SPELLINGS.md](SPELLINGS.md). Sentence case everywhere; no uppercase section labels. Strings go in `values` and `values-iw`.

## How to check a screen

The renders run on the JVM, with no emulator (docs/DEVELOPMENT.md "Day info", ARCHITECTURE_SPEC "Roborazzi").

1. **Render it.**
   - Day-dependent screens (month, day sheet peek and expanded, Agenda, Zmanim, Month widget) for a date that exercises the change: `scripts/dayinfo DATE --city Jerusalem --render all --render-only --out /tmp/<task>/renders`, then again with `--lang he --theme dark`, and `--font-scale 2` (add `--size fold8_cover` for narrow layouts). Pick dates that show the case: an ordinary day, Erev Shabbat, Yom Tov, a fast, Rosh Chodesh, Chanukah.
   - Every other screen and state: the Roborazzi tests in `app/src/test/java/.../screenshots/` (baselines in `app/src/test/screenshots/`, English light and Hebrew dark). Record with `:app:recordRoborazziDebug --tests '*.screenshots.*'` and look at the changed PNGs; `-Plevana.audit.size=…` / `-Plevana.audit.fontScale=2` render all screens at another size or font into a directory outside the worktree.
2. **Compare with this file**, in English light, Hebrew dark and 200% font:
   - Colours are theme roles with the meanings above; nothing new is vivid; a holiday theme (`settings_appearance_forced_theme_*`, `app_calendar_forced_theme_*`) changes only the accent.
   - The type style and weight for each kind of text matches the table; times trail, secondary lines are `onSurfaceVariant`.
   - Spacing is on the grid and matches neighbouring screens; flat list or card is chosen as in Surfaces; shapes come from the theme.
   - Hebrew is fully mirrored, Hebrew-only, with directional icons flipped and no clipped or overlapping text; at 200% rows grow and nothing truncates that the same screen shows in full at 100%.
   - Icons come from `LevanaIcons` with the meaning in the map; words match the glossary.
   - Compare against the screen's previous baseline too: anything that changed and wasn't meant to is a regression.
3. **Record the evidence** in the task notes: the commands, the render paths, and what was compared. A deliberate change re-records the affected baselines in the same commit.

Use an emulator only for what the JVM renders can't show (widgets on the launcher, real fonts and insets; see AGENTS.md).
