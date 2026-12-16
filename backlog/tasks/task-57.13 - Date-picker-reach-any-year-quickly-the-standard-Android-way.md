---
id: TASK-57.13
title: 'Date picker: reach any year quickly, the standard Android way'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T11:00:29Z'
labels:
  - design-review
dependencies: []
references:
  - specs/reviews/2026-11-01-figma-design-review.md
parent_task_id: TASK-57
priority: low
type: feature
ordinal: 83000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner direction (2026-12-16): follow the standard Android / Material 3 date picker rather than inventing something. Its year selection scrolls across a wide range (roughly 1900–2100) and it lets you type a date or year directly (M3's input mode, toggled with the pencil / keyboard icon). Aim for the minimal change to today's shared dual-calendar picker (TASK-45, refined in TASK-57.14/57.28): picking a far-away year is an edge case, so the everyday flow (picking a date near today) must stay exactly as it is and not get more cluttered.

Data: SupportedHebrewYears already allows 5600–6000 (about 1839–2240), the single source for event and birthday years. The year list should span the supported range (or a standard subset such as 1900–2100 and the matching Hebrew years, whichever is simpler and consistent), in both calendar modes (Hebrew-led and Gregorian-led), English and Hebrew.

Wanted:
- A scrollable year list that opens near the selected year and covers the whole range, like M3's year selection.
- A way to type the year (or the date) directly, accepting a Hebrew year (e.g. 5745 / תשמ״ה if practical) in Hebrew-led mode and a Gregorian year (1985) in Gregorian-led mode, with validation against the supported range. Reuse M3's input-mode pattern where it fits.
- Nothing else changes in the picker.

Process: first check what the picker does today (the year grid in the review showed only 5780–5794; it may already scroll further after TASK-45). Design in Figma on its own task page, 'TASK-57.13 — Date picker year range', from existing components, light/dark/Hebrew, showing the unchanged main flow, the year list and the typed-input state. Then stop for the owner's review before implementing.

Finding for context (specs/reviews/2026-11-01-figma-design-review.md): D2 (Medium), year grid shows 5780–5794 only, no indication of scroll range, no typed input; birth years in the 5690s–5750s are the common case for birthdays and yahrzeits.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Design on a Figma task page, approved by the owner, showing the unchanged main flow, a year list across the supported range and typed year/date input, in light, dark and Hebrew
- [ ] #2 Implemented: any supported year is reachable quickly by scrolling or typing, in Hebrew-led and Gregorian-led modes; picking a date near today works exactly as before
- [ ] #3 Verified on an emulator in English and Hebrew; affected screenshot baselines updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
**Status: design ready for owner review (2026-12-16). No app code changed yet.**

Figma: file E1IFrxKcldXbXnvXy5Nzhd, page "TASK-57.13 — Date picker year range" (175:10848), https://www.figma.com/design/E1IFrxKcldXbXnvXy5Nzhd?node-id=175-10848

### What the picker does today (checked in code and baselines)
- `ui/datepicker/HebrewDatePickerDialog.kt`: tapping the month title (with the ▼/▲ arrow) toggles `yearListOpen`. The day grid is replaced by `YearGrid`, a 3-column `LazyVerticalGrid`, and the chevrons are hidden. Hebrew-led cells show the letter year over the number (52dp). Gregorian-led cells show the number (40dp). The viewed year is a filled pill and the current year has a ring.
- **The range is already the full supported range.** `DatePickerReducer.yearOptions` returns `SupportedHebrewYears.range` (5600–6000) or `SupportedHebrewYears.gregorianYears` (1840–2239, the Gregorian years fully inside it). The list opens with the viewed year on the third row (`rememberLazyGridState(initialFirstVisibleItemIndex = (viewedIndex/3 - 2)*3)`). Picking a year moves the selection to the same day and month in that year (month-fitting for Adar and day 30) and closes the list.
- So review finding D2 ("5780–5794 only") described the old Figma frame (28:2312), not the app. Baselines `picker_year_list_en_light/he_dark.png` show 5780–5794 only because the grid is clipped at that height. What is actually missing is **typed input**. Scrolling 401 Hebrew rows × 60dp is long but works. M3's 1900–2100 list is about half that length.

### Material 3 reference (what to reuse vs mirror)
- Compose `DatePickerDefaults.YearRange = 1900..2100`. `rememberDatePickerState(yearRange, initialDisplayMode)`. `DatePicker(showModeToggle = true)` shows a header icon button that switches between `DisplayMode.Picker` (Edit/pencil icon) and `DisplayMode.Input` (DateRange/calendar icon). The year picker is a 3-column grid opened from the month/year menu button (arrow rotates), and the month chevrons hide while it is open. Input mode is one `OutlinedTextField` with label "Date", the locale pattern as placeholder (e.g. MM/DD/YYYY), digits only, delimiters inserted. It validates once the full pattern length is typed, with three errors: wrong pattern, year out of range, date not allowed. Sources: androidx `compose/material3/.../DatePicker.kt` and `DateInput.kt` (androidx-main, raw.githubusercontent.com/androidx/androidx), developer.android.com/develop/ui/compose/components/datepickers, developer.android.com/reference/kotlin/androidx/compose/material3/DatePickerDefaults. MDC `MaterialDatePicker` has the same text/calendar input-mode toggle (github.com/material-components/material-components-android/blob/master/docs/components/DatePicker.md). The framework `android.widget.DatePicker` calendar mode has a separate year list and no text input.
- **Not reusable directly:** `DateInputContent`, `DateInputValidator` and `YearPicker` are internal/private, and `CalendarModel` is internal and Gregorian-only. The M3 `DatePicker` cannot show our dual Hebrew/Gregorian grid. **Mirror** the M3 pattern inside Levana's picker: same toggle icons and placement idea, same "Enter date" headline, an outlined text field, the same error kinds, OK unavailable while invalid. **Reuse** `OutlinedTextField`, `ExposedDropdownMenuBox` (Hebrew month), the existing `YearGrid` unchanged, and `DatePickerReducer` rules (`isAllowedHebrewYear`, `HebrewDateMatcher.monthForYear/clampDay`).

### Decisions proposed
1. **Range: keep the full supported range** (5600–6000 / 1840–2239), not 1900–2100. It is already implemented, it is the single TASK-24 source for event and birthday years, and a 1900–2100 subset would make some valid stored years unreachable from the list while still valid when typed. No range change.
2. **Year list: unchanged.** The design frames only refresh it to show a far year (5745 / 1984) opened on the third row.
3. **Add input mode, M3-style:** a 48dp icon button in the title row between the title and the Hebrew/Gregorian selector. Pencil (`Icons.Filled.Edit`, "Type a date" / "הקלדת תאריך") switches to typed input, and the title becomes "Enter date" / "הזנת תאריך". In input mode the icon is a calendar (`Icons.Outlined.CalendarToday`, existing Figma icon/calendar_today; "Choose on calendar" / "בחירה בלוח השנה") and switches back to the grid showing the typed date's month. The leading-calendar selector stays and decides the field format. Footer and buttons are unchanged. This is the only visible change in the everyday flow.
4. **Typed input, Gregorian-led:** one field "Date" / "תאריך", digits only, delimiters inserted, pattern from the UI locale (`DateTimeFormatterBuilder.getLocalizedDateTimePattern(SHORT)` normalised to dd/MM/yyyy-style 2-2-4 digits, as M3 does). The supporting text shows the pattern ("DD/MM/YYYY").
5. **Typed input, Hebrew-led:** three fields in one row. Day (64dp): 1–30 or Hebrew letters (כ׳, ט״ו). Month (dropdown, the months of the typed year: Adar I/II in a leap year, plain Adar otherwise; Nisan-to-Elul order follows the app's existing month list). Year (96dp): **digits 5745 or Hebrew letters תשמ״ה / ה׳תשמ״ה**. Letters are parsed by summing letter values after removing geresh/gershayim/quotes/spaces. A leading thousands letter (ה׳) adds 5000, and a value under 1000 also gets +5000. Final forms (ך ם ן ף ץ) count like ordinary letters. Supporting text "Year: 5745 or תשמ״ה". Parsing is practical and testable by round-trip against `HebrewDateText.hebrewYear(y)` for every year 5600–6000.
6. **Validation** (on each change, error shown once a field is complete or on focus loss):
   - Year outside the range (or not `extraHebrewYear`): "Enter a year from 5600 to 6000" / "Enter a year from 1840 to 2239".
   - A day the month lacks that year: "Cheshvan 5745 has 29 days" (Hebrew-led) or "Not a valid date" (Gregorian).
   - Malformed: "Use DD/MM/YYYY".
   - While invalid or incomplete, OK is disabled and the footer keeps the last valid selection. A valid entry updates `selection` live, so the footer shows both calendars as in the grid.
   - Unlike PickYear, typed input does not clamp silently: an impossible day is an error. Adar II typed for a non-leap year cannot happen, because the dropdown only lists that year's months.
   - Hebrew UI uses Hebrew strings in `values-iw`.
7. **Unchanged:** day grid, month header and chevrons, the year list and its range, leading-calendar switching, footer, OK/Cancel, all call sites (event and birthday editors, Go to date, agenda, developer override) and their APIs. The dialog opens in picker mode every time; the input mode is not persisted (M3 default `initialDisplayMode = Picker`).

### Code changes (implementation step, after owner approval)
- `DatePickerState`: add `inputMode: Boolean = false` and an `input: DateInputState?` holding the raw field texts, the parsed result and the error kind.
- `DatePickerIntent`: add `ToggleInputMode`, `EditInput(field, text)` and `PickInputMonth(month)`.
- `DatePickerReducer`:
  - `ToggleInputMode` seeds the fields from `selection`. Switching back runs `showSelection`.
  - `EditInput`/`PickInputMonth` parse and validate, setting `selection` when valid.
  - `SetLeading` while in input mode re-seeds the fields in the other format.
  - All of this is pure and unit-tested.
- New `DateInputParser` (pure Kotlin, next to the reducer): Hebrew numeral parse (letters → Int), Hebrew-led date (day, month, year → `LocalDate?` + error), Gregorian locale pattern parse. Uses `HebrewDateMatcher`/KosherJava `JewishDate`, no new calendar maths.
- `HebrewDatePickerDialog.kt`:
  - Add the toggle `IconButton` in the `TitleBesideOrAbove` trailing slot before `CalendarModeSelector`. The title stacks above on narrow or large-font windows as now.
  - In input mode, replace `MonthHeader`, divider and `BODY_HEIGHT` box with a `DateInputFields` composable: OutlinedTextFields, `ExposedDropdownMenuBox` for the Hebrew month, keyboard Number for Gregorian and Text for Hebrew-led letters (digits also accepted), ImeAction.Done confirms if valid.
  - The OK button gets `enabled = state.canConfirm`.
- Strings (values + values-iw): enter-date title, two toggle labels, Day/Month/Year/Date labels, supporting/pattern text, three error messages.
- No change to `SupportedHebrewYears`, the year grid, or call sites.

### Test plan
- Unit tests (`DatePickerReducerTest`, new `DateInputParserTest`):
  - Toggle seeds the fields and the round-trip returns the same selection.
  - Hebrew numeral parse round-trips all of 5600–6000. ה׳ prefix, gershayim variants (״ vs "), and final letters are handled; invalid strings are rejected.
  - Range bounds 5599/5600/6000/6001 and 1839/1840/2239/2240.
  - `extraHebrewYear` is accepted.
  - Day 30 in a 29-day month is an error. Adar in leap/non-leap years shows only valid months.
  - Gregorian pattern parsing for en/he locales, 29 Feb.
  - OK is disabled while invalid. Switching leading calendar in input mode keeps the selection.
- Roborazzi: existing picker baselines must be unchanged except for the new toggle icon in the title row (re-record `picker_*` and `foldable_*picker*`, review the diffs). Add `picker_input_hebrew_led_en_light`, `picker_input_error_en_light`, `picker_input_gregorian_led_he_dark`.
- Emulator (`android-debug`), English and Hebrew, light/dark:
  - Open the event editor and type 5745 / תשמ״ה, then 1984 in Gregorian-led.
  - Check the error states.
  - Toggle back to the grid on the typed month.
  - Go to date, birthday editor, developer override.
  - TalkBack labels on the toggle and fields.
  - Large font: the title row stacks.
- Build: `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.

### Open questions for the owner
1. Placement of the pencil: title row beside the Hebrew/Gregorian selector (designed, closest to M3), or only inside the year list (no change at all to the everyday grid)?
2. Hebrew-led input: three fields (Day · Month dropdown · Year, designed), or a simpler **year-only** field that moves the selection to the same day/month in that year, like picking from the list?
3. Range: confirm keeping the full supported range 5600–6000 / 1840–2239 rather than M3's 1900–2100.
4. Should the year list get a scrollbar or a first/last-year hint (D2's "no indication of scroll range")? M3 has none; not designed.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Design step (2026-12-16). Figma page 175:10848. Key frames:
- A · Light English (section 175:10849): A1 Hebrew-led grid + pencil 175:10853, A2 Hebrew-led year list on 5745 175:10989, A3 Hebrew-led typed 175:11054, A4 Hebrew-led typed error 175:11190, A5 Gregorian-led grid + pencil 175:11326, A6 Gregorian-led year list on 1984 175:11516, A7 Gregorian typed 175:11706, A8 Gregorian typed error 175:11896.
- B · Dark (section 175:10850): 178:21912, 178:22049, 178:22115, 178:22160, 178:22281.
- C · Hebrew RTL (section 175:10851): C1 grid + pencil 175:12086, C2 year list 175:12222, C3 typed תשמ״ה 175:12358, C4 typed error 175:12494.
- Building blocks (section 175:10852), notes card 178:22413.
Built from clones of the production picker frames (28:2059, 28:2312, 28:1752, 44:2712) and existing components (Icon button 5:24 with icon/edit 18:61 and icon/calendar_today 5:11, Text field / Outlined 19:71, Date picker / Year 20:242). The RTL narrow text fields in C3/C4 are detached local copies (see handover). Sample dates are illustrative. Nothing on the Components/Screens pages was changed.
<!-- SECTION:NOTES:END -->
