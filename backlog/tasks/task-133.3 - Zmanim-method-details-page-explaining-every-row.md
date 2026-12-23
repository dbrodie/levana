---
id: TASK-133.3
title: Zmanim method details page explaining every row
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T12:39:16Z'
updated_date: '2026-12-23T16:01:03Z'
field_updated_at:
  status: '2026-12-23T15:56:33.513Z'
  assignee: '2026-12-23T15:56:33.513Z'
  content: '2026-12-23T16:01:03.795Z'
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
- [ ] #1 For each method, every row it shows has a plain explanation of what the time is for and how this method computes it, in English and Hebrew
- [ ] #2 The page opens from the method chooser and the Zmanim screen
- [ ] #3 The rule wording agrees with the engine's table
- [ ] #4 Build, unit tests, lint and Roborazzi verification pass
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
From TASK-133.1 (coordinator, 2026-12-23): Sephardi – Rav Ovadia Yosef lists "Misheyakir (lechatchila)" (60z before sunrise) before "Misheyakir (bedieved)" (66z), as Moreshet Maran does, so the earlier time comes second; confirm the order on the details page (or put them in time order). The line labels are being confirmed in TASK-133.2.
<!-- SECTION:NOTES:END -->
