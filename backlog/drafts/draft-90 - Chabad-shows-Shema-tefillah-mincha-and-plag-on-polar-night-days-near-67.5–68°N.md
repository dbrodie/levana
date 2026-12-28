---
id: DRAFT-90
title: >-
  Chabad shows Shema, tefillah, mincha and plag on polar-night days near
  67.5–68°N
status: Draft
assignee: []
created_date: '2026-12-28T15:03:24Z'
labels:
  - zmanim
  - halacha
  - bug
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found while making the zmanim methods data (TASK-134.1); the behaviour is the pre-engine code's and is kept identical on purpose.

Chabad's Shema, tefillah, mincha gedolah, mincha ketanah and plag are seasonal hours of the Baal HaTanya day (the sun 1.583° below the horizon before sunrise to 1.583° after sunset), which KosherJava computes without the app's polar-day rule (every degree time is null on a day with no sunrise or sunset at sea level). Where the midday sun stays between about 0.83° and 1.58° below the horizon (latitudes about 67.4–68.1°N in late December), there is no sunrise, sunset or chatzot, but a Baal HaTanya "day" of about an hour still exists, so those five lines are shown squeezed around midday.

Repro (any build since TASK-133.1): Chabad, a place at Kiruna (67.8558, 20.2253, Europe/Stockholm). 2026-12-21: Sof zman Shema (Baal HaTanya) 11:17:30, tefillah 11:24:03, Mincha gedolah 11:40:24, Mincha ketanah 12:00:02, Plag hamincha 12:08:13; no Netz, Shkia or Chatzot. 2026-12-15 the same pattern.

Proposal: apply the polar-day rule to a degrees day too (in the engine, `ZmanimMethodCalendar.dayOf` for `Day.Degrees`), so these lines are hidden like every time we can't show well (owner preference: hide what we can't support). One line in the engine; ZmanimMethodGoldenTest's snapshot and ZmanimMethodEngineTest's oracle would need the change recorded.

Originating task: TASK-134.1.
<!-- SECTION:DESCRIPTION:END -->
