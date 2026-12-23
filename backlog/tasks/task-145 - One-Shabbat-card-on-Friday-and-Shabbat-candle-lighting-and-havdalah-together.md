---
id: TASK-145
title: 'One Shabbat card on Friday and Shabbat: candle lighting and havdalah together'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T20:34:55Z'
updated_date: '2026-12-23T20:34:56Z'
field_updated_at:
  status: '2026-12-23T20:34:56.016Z'
  assignee: '2026-12-23T20:34:56.017Z'
labels:
  - daysheet
  - shabbat
  - design
dependencies: []
priority: medium
ordinal: 160000
workflow_history:
  - at: '2026-12-23T20:34:55Z'
    status: To Do
  - at: '2026-12-23T20:34:56Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner (2026-12-23): the day sheet splits Shabbat across two cards. Friday's card (ui/daydetail/DayCards.kt, DayCardModel.Shabbat isErev=true) shows the coming Shabbat's parasha and candle lighting; Saturday's (isErev=false) shows the parasha and havdalah (and the Rabbeinu Tam line). Example, Jerusalem 2027-01-08/09 (scripts/dayinfo): Friday 'Shabbat (coming) · Parashat Vaera | Candle lighting 16:16'; Saturday 'Shabbat · Parashat Vaera | Havdalah 17:32 | Havdalah (Rabbeinu Tam) 18:10'. The owner: it makes no sense to split it; someone opening either day wants both.

Wanted: one Shabbat card, the same on Friday and on Shabbat, with everything about that Shabbat: parasha and special Shabbat (Mevarchim with the molad, Shabbat Chanukah etc. as today), candle lighting (with its basis line) and havdalah (with the Rabbeinu Tam line where the method has it), each labelled with its day (e.g. 'Friday' / 'Saturday night' or tonight/tomorrow relative to the day shown), in the card's existing style.

Consider and decide with the owner (render first): the same treatment for Yom Tov and for Shabbat/Yom Tov runs (Yom Tov into Shabbat, two-day Yom Tov: candle lighting each evening, the final havdalah), which today follow the same erev/day split; and what the Agenda, the Tonight card and the month-grid chips show (they may stay as they are). Keep the single calculation source (TASK-138 CalendarContext, keyTimes) — no second computation.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 On Friday and on Shabbat the day sheet shows the same Shabbat card with the parasha/special Shabbat, candle lighting with its basis and havdalah (and Rabbeinu Tam where shown), each time labelled with its day
- [ ] #2 Yom Tov and Shabbat/Yom Tov runs handled as the owner decides after seeing renders
- [ ] #3 Renders (EN light, HE dark, 200% font) for an ordinary Shabbat, Shabbat Mevarchim, a Yom Tov run, checked against specs/DESIGN.md; tests updated; the gate passes
<!-- AC:END -->
