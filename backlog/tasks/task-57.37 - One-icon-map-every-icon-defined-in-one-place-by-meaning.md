---
id: TASK-57.37
title: 'One icon map: every icon defined in one place, by meaning'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-18T07:46:44Z'
updated_date: '2026-12-18T07:47:08Z'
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
- [ ] #1 One file defines every icon the app draws by meaning; no screen or widget references Icons.* or R.drawable.ic_* directly, enforced by a unit test
- [ ] #2 Candle lighting is the candle, Havdalah the flame, Rosh Chodesh NightsStay, Chanukah Celebration, in the Agenda, day sheet, month grid, date picker, Settings, walkthrough and widgets
- [ ] #3 The six Settings rows that shared the sunset icon each have a fitting icon chosen by the owner
- [ ] #4 Content icons Outlined; the drawer follows the M3 selected/unselected pattern
- [ ] #5 Figma instances and an icon-map table updated; baselines re-recorded; full gate passes; verified on an emulator EN+HE
<!-- AC:END -->
