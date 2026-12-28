---
id: TASK-134.1
title: 'Zmanim method engine: the five presets as data'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-28T14:13:19Z'
updated_date: '2026-12-28T15:15:00Z'
field_updated_at:
  status: '2026-12-28T15:15:00.638Z'
  assignee: '2026-12-28T14:13:28.033Z'
  content: '2026-12-28T15:03:25.031Z'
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
  - at: '2026-12-28T14:44:48Z'
    checked: {ac: [1, 2, 3, 4]}
  - at: '2026-12-28T15:15:00Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Move the five built-in zmanim methods (ZmanimMethodCalendar's per-method when branches) onto a per-row formula engine, as designed in TASK-134's notes (direction B). No visible change: every time, every line, its keys, the details-page texts, reminders, widgets, fasts and Shabbat ends stay identical. The engine and its data model are what TASK-134.2's Custom method builds on, so the formula vocabulary must cover a user-editable custom method too (serialisable to DataStore).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 A method is a data definition (fixed row set, each row a formula from the TASK-134 vocabulary); the five presets are five definitions; ZmanimMethodCalendar's public surface used by the app is unchanged
- [x] #2 Tests prove identical times for every row and event time of all five presets against the pre-refactor code, over many dates (incl. polar, DST, Erev Pesach, fasts) and places (Jerusalem, Tiberias, Tel Aviv, New York, London, a far-north city, southern hemisphere); ZmanimMethodSourcesTest still passes
- [x] #3 Details-page rule texts for the presets unchanged; Roborazzi baselines unchanged; the gate passes
- [x] #4 A definition round-trips through a serialised form (for Custom), with a test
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implementation (task agent, 2026-12-28)
- domain/zmanim/ZmanimFormula.kt: the vocabulary (Formula: Sun, Degrees, FixedMinutes, SeasonalMinutes, SeasonalHours over a Day, Transit, HalfDay, HalfNight, Relative + Offset, NotBefore, ByPlace; Day: SunriseToSunset, Degrees, FixedMinutes, SeasonalMinutes, FromDawn, MagenAvraham; Horizon SEA_LEVEL / PLACE_HEIGHT). All @Serializable with stable @SerialNames.
- domain/zmanim/MethodDefinition.kt: MethodTime (24 rows + 8 card times, fixed), MethodDefinition(basedOn, formulas, magenAvrahamDay = FromDawn, fastSecondEndName), PlaceKind, resolvedFor(place). MethodDefinitionJson: the stored form (encodeDefaults, ignoreUnknownKeys, "type" discriminator).
- domain/zmanim/ZmanimPresets.kt: the five methods as data.
- data/ZmanimMethodCalendar.kt: the engine; same public surface (constructor by ZmanimMethod, lines(), details(), alot, chatzot, sunset, nightfall, rabbeinuTam, hasRabbeinuTam, shabbatEnd, havdalahRabbeinuTam, fastEnd, fastSecondEnd(+Name), tishaBavEnd, tishaBavSecondEnd, fastSunset, height, sea, calendar()), plus a constructor taking a definition, `definition`, and `fastBegins` (ZmanimRepository's fast start now reads it; equal to alot in every preset). Names, keys, "shown only if later than" and every details sentence are derived by the engine; nothing textual is in the data.
- One internal difference, not visible: `height` is now 0 below sea level (it was the raw −200 for Tiberias in Sephardi, which every reader already treated as none).

Verification (tested commit: the TASK-134.1 engine commit on task-134.1-method-engine)
- Golden snapshot (commit 2f49651a, generated from the pre-engine code): app/src/test/resources/zmanim/method-golden.txt, ZmanimMethodGoldenTest. 5 methods × 17 places (Jerusalem, Tiberias, Tel Aviv, Bnei Brak, Be'er Sheva, Beitar Illit, Safed, Haifa, a no-country fix near Beit Shemesh, New York, London, Anchorage, Reykjavik, Bodø, Tromsø, Melbourne, Johannesburg): every line as shown (minute after rounding, keys, group), the Shabbat/Yom Tov card (candle lighting incl. after-nightfall, havdalah, its Rabbeinu Tam line), fast card (start, end, second end and its name, Tisha B'Av incl. postponed), holy-day end and evening start; curated dates (DST in US/EU/Israel/Australia, solstices, equinox, Erev Pesach, every fast of 5787 and its eve, postponed Tisha B'Av 2029/2032) in full text for 4 places, two years (2026-09-01..2028-09-30, 761 days) for all 17 as SHA-256; the details page (summary, rows, rules, notes) in full for every method and place. Passes unchanged on the engine.
- Exact oracle: ZmanimMethodEngineTest compares the engine with LegacyZmanimMethodCalendar (the pre-engine class kept verbatim in test sources) to the nanosecond: every line (name, keys in order, group, Instant, rule) and every public time, for all 5 methods × 18 places (the 17 + Kiruna) × 761 days (68k day evaluations), and the details page on the curated dates. Passes. A mutation (Ashkenaz 72 misheyakir 50 → 51 min) fails both tests.
- ZmanimMethodSourcesTest, ZmanimMethodDetailsTest, SelectableZmanimByCityTest and the rest unchanged and passing.
- MethodDefinitionJsonTest: every preset (and each resolved for Jerusalem / Israel / abroad) and a definition using every formula, offset and day kind round-trip to equal definitions; the JSON shape is pinned; unknown keys are ignored, unreadable text decodes to null.
- Gate: assembleDebug, testDebugUnitTest (1523 tests, 0 failures, 9 skipped), lintDebug, verifyRoborazziDebug: BUILD SUCCESSFUL; no screenshot baseline changed. Log: /tmp/task-134-1-gate.log.
- Drafts for the coordinator: backlog/handover/TASK-134.1.md (Chabad's Baal HaTanya times on polar-night days near 67.5–68°N, kept identical here; removing the legacy oracle after TASK-134.2).

Handover drafts filed at merge: DRAFT-90 DRAFT-91
<!-- SECTION:NOTES:END -->
