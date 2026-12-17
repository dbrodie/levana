---
id: TASK-57.4.10
title: 'Month grid chips: candle-lighting and havdalah times, event names (C3)'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:23:35Z'
updated_date: '2026-12-17T15:27:05Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 124000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 C3 (owner 2026-12-17).
- Friday (and erev Yom Tov): replace the generic 'Candles' chip with the candle-lighting time and a candle glyph, e.g. '🕯 4:33' (use a proper icon, not an emoji, if it fits the chip).
- Shabbat (and Yom Tov ending): show the Havdalah time (Shabbat out) with a havdalah-candle style glyph instead of only the parasha chip. Terminology per specs/TERMINOLOGY.md: 'Candle lighting' / 'Havdalah' (הדלקת נרות / הבדלה); the chip itself shows the glyph + time. TASK-57.12 plans Outlined.WbTwilight for candle lighting and Outlined.Bedtime for Havdalah — use or align with that icon map.
- Personal-event chip shows the event's name (e.g. 'Grandpa Moshe') instead of 'Personal event'; device events likewise their title where space allows.
- Keep the two-chip limit and sensible priority (holiday, parasha, times, events); full detail stays in the day sheet and content descriptions.
Design on a Figma task page first (specs/FIGMA.md), owner accepts, then implement. Coordinate with TASK-57.12 (chip text size floor 11sp) — the times must still fit.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Design on a Figma task page accepted by the owner
- [ ] #2 Friday/erev Yom Tov chip shows candle-lighting time with glyph; Shabbat/Yom Tov-out chip shows Havdalah time with glyph (EN+HE, 12/24h)
- [ ] #3 Personal and device event chips show the event name
- [ ] #4 Content descriptions read the full meaning (e.g. 'Candle lighting 4:33 PM')
- [ ] #5 Screenshots re-recorded; Figma production frames updated
- [ ] #6 Edge case verified: Shabbat followed directly by Yom Tov (and Yom Tov → Shabbat, two-day Yom Tov second night) — Saturday shows no Havdalah but the later candle lighting for Yom Tov (after tzeit); results recorded; any app error goes in the handover as a separate fix (owner: open a task, don't start it)
<!-- AC:END -->
