---
id: TASK-57.12
title: Text size floor, one icon map and Figma foundations hygiene
status: To Do
assignee: []
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T19:27:22Z'
labels:
  - design-review
  - store-listing
dependencies: []
references:
  - specs/reviews/2026-11-01-figma-design-review.md
parent_task_id: TASK-57
priority: medium
type: chore
ordinal: 82000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decisions (2026-12-16): cover all of the re-review's open findings in this one task, including the Figma-only hygiene; yahrzeit uses the flame everywhere and Chanukah moves to Celebration; Developer settings stay visible by default (no change).

Re-scoped on 2026-12-16 after TASK-57.2, TASK-68, TASK-57.19 and TASK-57.1 changed most of the original findings. The remaining user-facing gaps are two:

- **Text below Material 3's smallest style** (labelSmall, 11sp) in the month grid, the date picker and the month widget.
- **Icons that mean different things on different screens.**

Fix both the standard way, with theme styles and Material icons, and nothing custom. Update Figma first, then code (specs/FIGMA.md).

**1. Text size floor 11sp (C1, D4, F1)**

- Month grid (`ui/calendar/CalendarScreen.kt:569,585,606`): the secondary date (Hebrew letters in Gregorian mode, Gregorian day in Hebrew mode) and the event chips use plain `MaterialTheme.typography.labelSmall` (11/16) instead of the 9sp overrides. Chips keep Bold and their `ChipTone` colours. Longer names may ellipsize more; the day sheet and the chip's content description carry the full name.
- Date picker (`ui/datepicker/HebrewDatePickerDialog.kt:386,389`): both sub-labels go to 11sp, from 9 and 10. Use `labelSmall`, or 11sp with a compact line height if 16 doesn't fit the 44dp cell.
- Month widget (`widget/MonthWidget.kt:281`): the Gregorian day in the full layout goes from 9 to 11sp.
- Keep the existing 1.3× font-scale cap for grid and picker cells (`CappedFontScale`).
- Figma: restyle `Day cell` 7:46, `Day cell / Event bar` 7:13, `Date picker / Day cell` 20:226 and the month widget frames on Widgets 54:73 with `label/small` / `app/labelSmall-bold`, plus a Hebrew 11sp style. Then delete `app/cell-micro`, `app/cell-micro-bold`, `hebrew/cell-micro`, `picker/gregorian-sub` and `picker/hebrew-sub`. `app/chip-micro` (8sp) goes too, after its four uses on the Onboarding reference page 1/9 are restyled.
- Optional: the walkthrough's mini-month illustration (`ui/walkthrough/WalkthroughIllustrations.kt:249,258`; 9/8sp) follows the grid, so it stays a faithful picture.

**2. One icon map, Outlined (A1, S3, F8)**

One function maps an observance or item kind to its icon. The Agenda, the day sheet (cards and event rows), the date-picker chip, My events and Settings all use it:

| Item | Icon |
|---|---|
| Candle lighting | `Outlined.WbTwilight` |
| Shabbat / parasha | `AutoMirrored.Outlined.MenuBook` |
| Rosh Chodesh | `Outlined.NightsStay` (Agenda changes from Celebration) |
| Havdalah | `Outlined.Bedtime`, since NightsStay now means Rosh Chodesh |
| Yahrzeit | **one** icon everywhere: Settings yahrzeit rows, My events, day sheet event rows, Agenda: `Outlined.LocalFireDepartment` (memorial candle; owner decision 2026-12-16). Chanukah moves to `Outlined.Celebration` like the other rabbinic holidays. |
| Other holidays | `Outlined.Celebration`; fasts `Outlined.NoFood`; Omer `Outlined.Stars` |
| Birthday / personal event | `Outlined.Cake` / `Outlined.Event`, Outlined everywhere (My events and day sheet rows are Filled today) |
| Settings → Halachic times | `Outlined.Schedule` |
| Settings → Developer | `Outlined.Code` |
| Delete | `Outlined.Delete` everywhere (My events uses Filled today) |

The drawer follows the M3 navigation-drawer pattern (Outlined; Filled only for the selected destination) or is all Outlined. Top-bar action glyphs that look the same in both styles may stay as they are.

Figma: apply the same icons to `Settings / List item` instances on Settings frames (Light/Dark/Hebrew), `Agenda / Card`, `My events / List card` 20:190 and `Day sheet / Event row` 40:516. Add `icon/cake_outlined`, since only the Filled cake exists today. Delete the Filled duplicates (`icon/event`, `icon/delete`, `icon/person`, `icon/cake`, `icon/location_on`) once no instance uses them.

**3. Settings cards without shadow (F6)**

`ui/settings/SettingsComponents.kt:26`: remove the 1dp elevation and keep the `surfaceContainerLow` fill (M3 filled card). Figma: remove the `elevation/1` effect from the Settings "Group —" frames. Skip this item if TASK-57.4 S5 turns Settings into a flat list first.

**Out of scope, with reasons:**

| Finding | Why not here |
|---|---|
| F2 | Brand colour; owner accepted the TASK-57.19 scheme; DRAFT-23 |
| F3 | The LTR/RTL variants are the file's convention |
| F5 | Radius scale is cosmetic and would re-baseline everything |
| F7 | Naming |
| R7 | The platform font is the standard Roboto + Noto Sans Hebrew pairing |

Store listing: the month grid (store screenshots with the calendar), the date picker and Settings change visibly. The coordinator re-renders them at release.

**4. Figma foundations hygiene (Figma only; F4, F9, F10, F5 Figma part)**

- **F4:** a note on the Components page (4:2) and one line in `specs/FIGMA.md`: "Interactive components (Button, Text field, Switch, Checkbox, Radio, Drawer item, Tab) use Material 3's default states; only states that differ from M3 are drawn." Add `Text field / Outlined` State=Error when a design needs it (TASK-57.13's handover draft).
- **F9:** set each text style's line height to the `ui/theme/Type.kt` value (e.g. body/medium 14/20, label/small 11/16); all are AUTO today except `list/*`. Merge `hebrew/body-medium-on` (1 use) into `hebrew/body-medium`.
- **F10:** one line in the Foundations header (32:5) pointing to `specs/TERMINOLOGY.md` for date/time/number formatting. Add a short chip-tone legend: holiday category → `ChipTone` → container/on-container role, as settled by TASK-57.19.
- **F5, Figma part:** after DRAFT-3 replaces the old day-sheet frames, delete `radius/quickCard` (14) and the retired `Quick zman card` 7:80 / `Day badge` 7:81 components, which also removes 108 `elevation/1` uses.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Grid secondary date, grid chips, picker sub-labels and the month widget's Gregorian day render at ≥ 11sp at font scale 1.0. No `sp` literal below 11 remains under `ui/` or `widget/`, except the optional walkthrough illustration if left as is (then recorded with its reason).
- [ ] #2 Verified at font scale 1.0 and 1.3 on a 360dp-wide phone and the fold cover screen, in English and Hebrew, Gregorian and Hebrew modes: no clipped Hebrew numerals, the picker's holiday dot and first-cell month label still fit, chips ellipsize cleanly. Evidence recorded.
- [ ] #3 One shared icon mapping is used by Agenda, day sheet, picker chip, My events and Settings. Rosh Chodesh, Havdalah and yahrzeit each have one icon that no other item uses. Halachic times and Developer have their own icons. Content icons are Outlined.
- [ ] #4 Settings group cards have no shadow, or the item is recorded as superseded by TASK-57.4 S5.
- [ ] #5 Figma updated before code: Day cell, Event bar, Date picker / Day cell, widget frames, Settings, Agenda, My events and Day sheet event row match the app. The sub-11sp text styles and unused Filled icon duplicates are deleted.
- [ ] #6 Build, unit tests and lint pass. Changed Roborazzi baselines were reviewed and re-recorded deliberately.
- [ ] #7 Components page and specs/FIGMA.md state the M3-default-states rule
- [ ] #8 Every text style has the Type.kt line height; `hebrew/body-medium-on` is gone
- [ ] #9 Foundations header links TERMINOLOGY.md and shows the chip-tone legend
- [ ] #10 `radius/quickCard` and the retired Quick zman card / Day badge components are removed (after DRAFT-3) (if DRAFT-3 is not done yet, record this item as pending on it)
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Coordinator, 2026-12-16: DRAFT-3 archived (owner: Figma need not be data-perfect), so AC #10 no longer waits on it.
<!-- SECTION:NOTES:END -->
