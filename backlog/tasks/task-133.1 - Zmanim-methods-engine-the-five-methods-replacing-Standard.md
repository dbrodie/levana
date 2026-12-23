---
id: TASK-133.1
title: 'Zmanim methods engine: the five methods replacing Standard'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T12:39:16Z'
updated_date: '2026-12-23T12:39:24Z'
field_updated_at:
  status: '2026-12-23T12:39:24.450Z'
  assignee: '2026-12-23T12:39:24.450Z'
labels:
  - zmanim
  - halacha
  - store-listing
dependencies: []
parent_task_id: TASK-133
priority: high
type: feature
ordinal: 151000
workflow_history:
  - at: '2026-12-23T12:39:16Z'
    status: To Do
  - at: '2026-12-23T12:39:24Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Implement the five zmanim methods of the parent task in the calculation layer, replacing the current "Standard" set. Read the parent task first; it is the specification. The evidence behind every row is in TASK-121's notes and the research reports under /tmp (/tmp/zmanim-presets-v3/REPORT.md, /tmp/preset2-fastend/REPORT.md, /tmp/preset3-itim/REPORT.md, /tmp/preset5-sephardi/REPORT.md, with their sources/ and tables/ directories).

Scope:
- A method model: for each method, which calculation fills each row (KosherJava 3.1.0 ready-made methods where they exist, our own building blocks — degree offsets, seasonal-minute offsets, custom day bounds — where they don't), and whether each row uses sea level or the city's bundled height (never GPS altitude).
- Rows with more than one time: GRA lines, Rabbeinu Tam lines, the stringent nightfall line (method 3), two misheyakir rows (method 5), a second fast end (methods 2 and 3).
- Rows that don't occur at the place and date are hidden as the parent says (no substitute time); the Chabad no-dawn case is a question for the coordinator.
- Fast times per method: start, one or two ends, Tisha B'Av and its eve card. FastTimes gains an optional second end, shown as an extra row on the fast card and the Tisha B'Av eve card; the fast notification keeps the first end only.
- End of Shabbat/Yom Tov (havdalah) per method, with the Rabbeinu Tam line where the method has one.
- The method is a stored preference with "Eretz Yisrael – Ashkenaz" as the value existing and new users get until subtask 2 adds the user-facing choice. Expose it in developer settings and in `scripts/dayinfo --set` so every method can be checked. Existing selectedZmanim (stored by row name) must keep working or be migrated.
- Tests pinned to the saved luach data: for each method, fixture times from the sources it was verified against (several cities, seasons and fast days), asserting every row within 60 s, and within the stated tolerance where the reports give a reason. Copy only the needed values into test resources and credit the sources in THIRD_PARTY_NOTICES as was done for the Ministry data (TASK-132).
- Update the Zmanim screen, day cards, widgets and notifications to the new rows; record the Roborazzi baselines that change.

Out of scope: the user-facing method choice, walkthrough and migration UI (subtask 2), the details page (subtask 3), Custom, chametz times (DRAFT-60), Yom Kippur as a fast (TASK-128).

Bring as questions to the coordinator, not guesses: any row the specification leaves unclear, any source row that misses by more than a minute, and any change to what existing users see beyond the method switch.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Every row of each of the five methods is computed as the parent task specifies, with sea level or the city's height per row
- [ ] #2 Rows that don't occur at the place and date are hidden, as the parent specifies
- [ ] #3 Fast cards and the Tisha B'Av eve card show a second end time where the method has one; the fast notification keeps the first
- [ ] #4 The method is a stored preference defaulting to Eretz Yisrael – Ashkenaz, settable in developer settings and scripts/dayinfo
- [ ] #5 Tests pin each method to its sources' saved times within 60 s (or a stated tolerance with its reason), and the sources are credited in THIRD_PARTY_NOTICES
- [ ] #6 Build, unit tests, lint and Roborazzi verification pass; changed baselines recorded
<!-- AC:END -->
