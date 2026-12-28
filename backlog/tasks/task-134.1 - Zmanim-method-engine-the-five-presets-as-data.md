---
id: TASK-134.1
title: 'Zmanim method engine: the five presets as data'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-28T14:13:19Z'
updated_date: '2026-12-28T14:22:35Z'
field_updated_at:
  status: '2026-12-28T14:13:28.033Z'
  assignee: '2026-12-28T14:13:28.033Z'
  content: '2026-12-28T14:22:35.998Z'
labels:
  - zmanim
  - halacha
dependencies: []
parent_task_id: TASK-134
ordinal: 161000
workflow_history:
  - at: '2026-12-28T14:13:19Z'
    status: To Do
  - at: '2026-12-28T14:13:28Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Move the five built-in zmanim methods (ZmanimMethodCalendar's per-method when branches) onto a per-row formula engine, as designed in TASK-134's notes (direction B). No visible change: every time, every line, its keys, the details-page texts, reminders, widgets, fasts and Shabbat ends stay identical. The engine and its data model are what TASK-134.2's Custom method builds on, so the formula vocabulary must cover a user-editable custom method too (serialisable to DataStore).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A method is a data definition (fixed row set, each row a formula from the TASK-134 vocabulary); the five presets are five definitions; ZmanimMethodCalendar's public surface used by the app is unchanged
- [ ] #2 Tests prove identical times for every row and event time of all five presets against the pre-refactor code, over many dates (incl. polar, DST, Erev Pesach, fasts) and places (Jerusalem, Tiberias, Tel Aviv, New York, London, a far-north city, southern hemisphere); ZmanimMethodSourcesTest still passes
- [ ] #3 Details-page rule texts for the presets unchanged; Roborazzi baselines unchanged; the gate passes
- [ ] #4 A definition round-trips through a serialised form (for Custom), with a test
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Plan (task agent, 2026-12-28)
1. Golden snapshot first, on the pre-refactor code, committed on its own: a test (ZmanimMethodGoldenTest) dumps, for all five methods at ~15 places (Jerusalem, Tiberias, Tel Aviv, Bnei Brak, Be'er Sheva, Beitar Illit, Haifa, a GPS fix in Israel with no country code, New York, London, Reykjavik, Bodø, Tromsø, Melbourne, Johannesburg): every line (name, keys, category, exact Instant) and every event time (alot, sunset, nightfall, Rabbeinu Tam, Shabbat end and its Rabbeinu Tam line, fast end and second end with its name, Tisha B'Av begin/end/second end, height) for every day of a year plus nidcheh Tisha B'Av / extra dates, and the repository's outputs built on them (getZmanim, getShabbatInfo, getFastTimes, getObservanceEnd/Start, candle lighting after nightfall, selectableZmanim). Curated dates (DST days, solstices, Erev Pesach, each fast and its eve, Tisha B'Av) are stored in full text; the full-year scan per method and place as a SHA-256 (the file would otherwise be megabytes). The details page (summary, rows, rules, notes, as resource names with their arguments) for every method and place in full text. Regenerated only with LEVANA_WRITE_GOLDEN=1.
2. Engine (data/zmanim/…): MethodDefinition = basedOn + formulas: Map<MethodTime, Formula> (fixed set of 24 rows + 9 event times; absent = off) + magenAvrahamDay + fast second-end label. Formula: a sealed, @Serializable vocabulary (degrees, fixed minutes, seasonal minutes, sunrise/sunset, seasonal hours into a day, chatzot transit/half-day, night midpoint, relative to another time, not-before, by-place internal). Names, keys, "shown only if later than" and the details texts are derived by the engine from the slot and the formula (no text in the data), reproducing today's exactly. KosherJava's arithmetic is reproduced step for step (Duration/12, (long)(nanos*hours)).
3. ZmanimMethodCalendar keeps its public surface (constructor by ZmanimMethod, lines(), details(), alot, sunset, nightfall, shabbatEnd, fast and Tisha B'Av times, hasRabbeinuTam, height, sea, calendar()), now a thin layer over the engine; plus a constructor taking a definition (for TASK-134.2).
4. Round-trip test: each preset definition → JSON (kotlinx.serialization) → equal definition, and the decoded one computes identical times.
5. Gate: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug (baselines unchanged). ZmanimMethodSourcesTest and ZmanimMethodDetailsTest unchanged and passing.
<!-- SECTION:PLAN:END -->
