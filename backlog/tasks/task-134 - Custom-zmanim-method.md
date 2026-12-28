---
id: TASK-134
title: Custom zmanim method
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T12:39:16Z'
updated_date: '2026-12-28T19:42:31Z'
field_updated_at:
  status: '2026-12-28T19:42:31.260Z'
  assignee: '2026-12-28T14:13:27.733Z'
  content: '2026-12-28T14:13:05.095Z'
labels:
  - zmanim
  - halacha
  - settings
dependencies:
  - TASK-133.2
priority: medium
type: feature
ordinal: 154000
workflow_history:
  - at: '2026-12-23T12:39:17Z'
    status: To Do
  - at: '2026-12-28T14:13:27Z'
    from: To Do
    status: In Progress
  - at: '2026-12-28T19:42:31Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
After the zmanim methods ship (TASK-133 and its subtasks), add a "Custom" option: start from one of the five methods and change only a small, coherent set of settings. The research proposal is /tmp/zmanim-presets-v3/REPORT.md section 3: seven settings (dawn and Magen Avraham day; misheyakir; mincha times; weekday nightfall; end of Shabbat and Yom Tov with a Rabbeinu Tam line on/off; end of a fast; sunset from the place's height), with coherence rules (the Chabad day only as the Chabad method; the Sephardi plag tied to the 13½-seasonal-minute nightfall; chametz deadlines follow the dawn/Magen Avraham setting).

Owner rules: cover the main customs with few options rather than many; whatever is offered must be high-confidence; hide what we can't support well.

Open questions to settle with the owner before implementation: whether dawn and the Magen Avraham day are one setting or two (Kipa and Hebcal need "dawn 16.1°, Magen Avraham 72 minutes"); which choices each setting offers given the five methods as shipped; how Custom appears in the details page.
<!-- SECTION:DESCRIPTION:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decisions (2026-12-28), design direction B: a per-row formula engine.

Engine
- A method is data: a fixed list of rows (the union of every built-in method's rows, ~22: Alot and Alot 72 line, Misheyakir and Misheyakir bedieved, sunrise, Shema/Tefillah Gra and MGA, Baal HaTanya Shema/Tefillah, chatzot, mincha gedolah/ketanah/plag Gra and MGA, sunset sea level and from height, nightfall and nightfall lechumra, Rabbeinu Tam, chatzot halaylah) plus the event times (Shabbat/Yom Tov end and its Rabbeinu Tam line, fast begins, fast end and second end, Tisha B'Av begin/end/second end). No user-created rows: only this fixed set; a row a method doesn't use is off.
- Each row has a formula from a small typed vocabulary (no scripting): sun N degrees below the horizon before sunrise/after sunset; N fixed minutes before sunrise/after sunset; N seasonal minutes before sunrise/after sunset; N seasonal hours into a day (Gra; the Magen Avraham day; Baal HaTanya); same as another row, or N (seasonal) minutes before/after it (e.g. Sephardi plag from nightfall); chatzot as transit or half-day; "not before X" (mincha gedolah 30 min after chatzot); sunrise/sunset basis sea level or the place's height. Internal-only for the presets: a rule that differs by place (Israel/Jerusalem/abroad). Engine-wide rules stay: polar-day nulls, no negative heights, apparent solar radius, "shown only if later than" for second lines.
- The five presets become five data definitions run by the engine, with identical times to today.

Custom
- Custom starts as a copy of one preset; the user edits each row's formula (kind, number, before/after). No generated rule text: the details page for Custom shows "Custom, based on <preset>" and each row's formula in short form (the user's number); preset texts stay as they are.
- Magen Avraham: one "Magen Avraham day" setting (default: same as the dawn row to its matching nightfall; or N degrees / N fixed minutes / N seasonal minutes). Each time that has an MGA version (Shema, tefillah, mincha gedolah, mincha ketanah, plag) gets its own checkbox "Also show the Magen Avraham time", initialised from the source preset.
- No coherence enforcement: offer sensible choices, but the user may combine freely. Wider choices are fine: the aim is that small communities with their own customs can use the app.
- Ignored for now: built-in fixes reaching customs copied earlier.
- Existing row display selection (Settings, Halachic times) still applies on top.

Subtasks: 134.1 engine refactor (no visible change); 134.2 Custom screen and editor.
<!-- SECTION:NOTES:END -->
