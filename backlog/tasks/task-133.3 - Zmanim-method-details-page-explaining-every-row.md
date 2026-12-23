---
id: TASK-133.3
title: Zmanim method details page explaining every row
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T12:39:16Z'
updated_date: '2026-12-23T18:24:19Z'
field_updated_at:
  status: '2026-12-23T18:24:19.993Z'
  assignee: '2026-12-23T15:56:33.513Z'
  content: '2026-12-23T18:24:19.993Z'
labels:
  - zmanim
  - halacha
  - store-listing
dependencies:
  - TASK-133.1
parent_task_id: TASK-133
priority: medium
type: feature
ordinal: 153000
workflow_history:
  - at: '2026-12-23T12:39:16Z'
    status: To Do
  - at: '2026-12-23T15:56:33Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T17:57:34Z'
    checked: {ac: [3, 4]}
  - at: '2026-12-23T17:58:05Z'
    checked: {ac: [1]}
  - at: '2026-12-23T18:24:19Z'
    from: In Progress
    status: Done
    checked: {ac: [2]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
A details page the user can open that explains, for each zmanim method (parent task), every row it shows: what the time is for (halachically, in one or two plain sentences) and how this method computes it (the rule in words, e.g. "72 minutes before sunrise", "when the sun is 16.1° below the horizon", "from the city's height in Jerusalem"), including the second lines (GRA, Rabbeinu Tam, stringent, לכתחילה/בדיעבד) and the fast and Shabbat-end rows.

- English and Hebrew, following specs/TERMINOLOGY.md and LANGUAGE_RULES.md.
- Opens from the zmanim method chooser (subtask 2) and from the Zmanim screen.
- The wording of each rule must agree with the engine's table (subtask 1); one source of truth for both is preferred.
- The explanations draw on the research reports listed in subtask 1 (they give the halachic basis of each time); no source names in the UI unless the coordinator decides otherwise — bring the question.
- Roborazzi renders for each method in English and Hebrew.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 For each method, every row it shows gives its name and its rule in that method, concise and factual, in English and Hebrew, with no "what it is for" lines
- [x] #2 The page opens from the method chooser and the Zmanim screen
- [x] #3 The rule wording agrees with the engine's table
- [x] #4 Build, unit tests, lint and Roborazzi verification pass
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Route and entry points: `ZmanimMethodDetailsRoute(method: String = "")` (a ZmanimMethod constant name; empty = the stored method), `ZmanimMethodDetailsScreen` in ui/zmanim/methoddetails/ with its own State/Intent/ViewModel (MVI). Top-bar title "Zmanim method" / "שיטת הזמנים". Entry from the Zmanim screen: a row at the top naming the current method with a chevron. TASK-133.2's chooser navigates with the same route (name sent to the coordinator).
2. One source of truth: each line in `ZmanimMethodCalendar.lines()` carries a required `rule` string resource chosen beside its calculation (location variants where the calculation varies: method 3 in Jerusalem, method 5 in Israel/abroad). The Shabbat, fast and Tisha B'Av rows get their rule resources beside `shabbatEnd`, `havdalahRabbeinuTam`, `alot` (fast start), `fastEnd`, `fastSecondEnd`, `tishaBavEnd`, `fastSunset`, assembled by one `observanceLines()` list. "What the time is for" is per row name (`ZmanName`), in one map. The page lists exactly the engine's lines for the user's city, so it can't drift from the calculation.
3. Page content per method: a one-paragraph summary of the method (and its height rule here), then cards per group (Morning, Afternoon, Evening, Night, Shabbat and Yom Tov, Fasts, Tisha B'Av), each row: name (Hebrew secondary in English), what it is for, how this method computes it; then notes (seasonal hours/minutes, degrees, sea level, rounding, hidden rows, candle lighting is the city's custom). English and Hebrew strings in values/values-iw; no source names.
4. Texts to the coordinator for review in /tmp/task-133.3/ before finalising.
5. Tests: every line of every method (several cities: Jerusalem, Bnei Brak, Brooklyn, London) has a rule and a purpose; Roborazzi screenshots of the page for each method, English light and Hebrew dark (plus light/dark both languages checked), and the Zmanim screen entry row.
6. Verify: full gate + :app:verifyRoborazziDebug, renders compared to specs/DESIGN.md, notes with evidence; commit on the branch.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implementation (TASK-133.3):
- Owner decision (relayed by the coordinator; supersedes the "what the time is for" part of the description and AC #1): the page gives each method's rules only, concise and factual. A 1–2 line factual summary of the method's basis; one rule per row; no purpose texts; notes only for hidden-below-depth (degree methods), rounding, and candle lighting from Settings (a note, no row); the misheyakir order as the engine has it. No source names. Texts v2 approved by the coordinator (/tmp/task-133.3/TEXTS.md; v1 in TEXTS-v1.md).
- One source of truth: each line in `ZmanimMethodCalendar.lines()` carries a `rule: ZmanText` (string resource + args, args may be ZmanTexts), composed beside its calculation from the same numbers it uses (degrees, minutes, seasonal hours, the basis: sea level or the city's height). Place variants where the calculation varies: method 3 in Jerusalem (Shkia from 786 m, Rabbeinu Tam, the start of Tisha B'Av), method 5 in Israel (height, 30-minute havdalah) and abroad (sea level, 7.165°). The Shabbat, fast and Tisha B'Av rules sit beside their properties. `details()` builds the page from `lines()` plus those, so the page lists exactly what the engine computes. Sephardi Mincha gedolah now reads "6½ seasonal hours after sunrise, from the city's height" (the GRA calculation it already used); no calculation changed.
- Page: `ZmanimMethodDetailsRoute(method: String = "")` (ZmanimMethod constant name; empty = stored method). `ZmanimMethodDetailsScreen(method, modifier, onClose: (() -> Unit)? = null, viewModel)`: as a route the app's top bar gives the title "Zmanim method" / "שיטת הזמנים" and back; with onClose (TASK-133.2's walkthrough overlay) it draws its own TopAppBar (title, LevanaIcons.Back with "Back") and a BackHandler, both calling onClose. Cards as on the Zmanim screen: summary, Morning, Afternoon, Evening, Night, Shabbat and Yom Tov, Fasts, Tisha B'Av, "About these times". Row: name (Hebrew secondary in English), rule (bodyMedium, onSurfaceVariant). Rules at the selected city.
- Entry: a row at the top of the Zmanim screen naming the method ("How each time is calculated"). TASK-133.2's chooser links with the same route / the overlay (AC #2's chooser half lands with 133.2).
- Strings: values/ and values-iw/method_details_strings.xml. Hebrew degree values carry an LRM after "°"; Hebrew hour counts are decimals (6.5), English fractions (6½), as approved.

Store listing: the Zmanim screen gains the method row at its top.

Verification (commits ea80023e + 861c3fbd):
- Gate `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug` on 861c3fbd: BUILD SUCCESSFUL, 1446 tests, 0 failed, 9 skipped (/tmp/task-133.3/gate4.log).
- `:app:verifyRoborazziDebug` on 861c3fbd: BUILD SUCCESSFUL (/tmp/task-133.3/verify3.log).
- `ZmanimMethodDetailsTest`: day rows equal the engine's lines (names, rules, groups) for every method in Jerusalem, Bnei Brak, New York and London, winter and midsummer; rules carry the calculation's numbers; Shabbat/fast rows follow the engine; Jerusalem and Israel/abroad variants; degree notes only for degree methods.
- `MethodDetailsOverlayTest`: the overlay shows its title; the back arrow and system back each call onClose.
- Baselines: method_details_{ashkenaz_degrees, ashkenaz_72_minutes, chabad, sephardi_abroad} (New York), method_details_{eretz_yisrael_ashkenaz_jerusalem, sephardi_jerusalem}, app_zmanim_method_details (opened from the Zmanim row), EN light + HE dark. Changed: app_zmanim_{en_light,he_dark} and foldable_zmanim_* (the new method row only). Before images: /tmp/task-133.3/before/.
- Renders of every method in EN/HE × light/dark with text dumps: /tmp/task-133.3/renders/; at 200% font: /tmp/task-133.3/renders-200/ (v2). Compared with specs/DESIGN.md: surfaceContainer cards with the zman group label style, type per the table, 16dp padding, Hebrew fully mirrored and Hebrew-only, 200% rows wrap without truncation, entry row uses LevanaIcons.OpenDetail.
- Limitation: JVM renders only; the overlay top bar has no baseline (unused in this branch; 133.2 renders it). No emulator needed.

AC #2 verified by TASK-133.2's SettingsScreenshotTest.zmanimMethodDetailsFromTheChooser (chooser info button opens Chabad's page through the real NavHost). CI run 51401403032 passed on master (247fc705); TASK-133.2 merged and passed CI.
<!-- SECTION:NOTES:END -->
